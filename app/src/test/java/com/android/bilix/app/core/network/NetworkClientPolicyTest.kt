package com.android.bilix.app.core.network

import android.app.Application
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.io.File
import java.net.Proxy
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

// 生产（ApiClient.kt:3535-3562）只在 appContext 就绪时把磁盘缓存挂到应用私有 cacheDir 下，
// 未就绪时整段跳过、不会回退到 /tmp，所以这类断言必须先给一个真实 Context。
// 注意：NetworkModule.okHttpClient 是进程级 by lazy 单例，谁先访问谁就把它定型。
// 全仓只有本类在 Robolectric 下碰它（另外几处引用 NetworkModule 的测试都是纯 JUnit，
// 走应用类加载器，与沙箱是两套静态状态），所以「先 init 再访问」是确定的。
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], manifest = Config.NONE, application = Application::class)
class NetworkClientPolicyTest {

    @Before
    fun setUp() {
        NetworkModule.init(RuntimeEnvironment.getApplication())
    }

    @Test
    fun sharedClient_allowsHttpTwoForMultiplexing() {
        assertTrue(
            NetworkModule.okHttpClient.protocols.contains(Protocol.HTTP_2),
            "Expected shared client to support HTTP/2, actual=${NetworkModule.okHttpClient.protocols}"
        )
    }

    @Test
    fun sharedClient_expandsHttpCacheBudget() {
        // 预算常量本身是 32MB（字面锚点，不引用生产常量本身）。
        assertEquals(32L * 1024 * 1024, NetworkModule.resolveApiHttpCacheBudgetBytes())

        val cache = NetworkModule.okHttpClient.cache
        val expectedBudget = 32L * 1024 * 1024

        requireNotNull(cache) {
            // okHttpClient 是进程级 by lazy 单例：首次解析时 appContext 还是空的，
            // 就不会挂上磁盘缓存（生产 core-data/.../ApiClient.kt:3538-3562）。
            "Expected shared client to expose an HTTP cache (okHttpClient first resolved without appContext?)"
        }
        assertEquals(expectedBudget, cache.maxSize())
        // 缓存目录必须落在应用私有 cacheDir 下，不能回退到系统临时目录根
        // （生产 resolveHttpCacheDirectory 用 appContext.cacheDir，注释 ApiClient.kt:3535-3537：
        //  /tmp 在 Android 上不可写，okhttp3.Cache 重建目录会抛异常并阻断清理流程）。
        // 这里比的是目录层级、不是某个具体实例的 cacheDir 对象：okHttpClient 是进程级 by lazy
        // 单例，首次解析时用的 application 可能是另一个测试方法的实例（Robolectric 每个方法
        // 各建一份），比对象会随用例执行顺序时绿时红。
        assertEquals("okhttp_cache", cache.directory.name)
        assertEquals("cache", cache.directory.parentFile?.name)
        assertNotEquals(
            File(System.getProperty("java.io.tmpdir")).absolutePath,
            cache.directory.parentFile?.absolutePath,
        )
    }

    @Test
    fun playbackClient_bypassesSystemProxyButKeepsProtocols() {
        val sharedClient = OkHttpClient.Builder()
            .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
            .build()

        val playbackClient = NetworkModule.buildPlaybackOkHttpClient(sharedClient)

        assertEquals(Proxy.NO_PROXY, playbackClient.proxy)
        assertEquals(sharedClient.protocols, playbackClient.protocols)
    }

    @Test
    fun guestClient_allowsHttpTwoForFallbackRequests() {
        assertEquals(
            listOf(Protocol.HTTP_2, Protocol.HTTP_1_1),
            NetworkModule.guestOkHttpClient.protocols
        )
    }

    @Test
    fun sharedProtocolPolicy_keepsHttpTwoWithHttpOneFallback() {
        assertEquals(
            listOf(Protocol.HTTP_2, Protocol.HTTP_1_1),
            NetworkModule.resolveSharedNetworkProtocols()
        )
    }

    @Test
    fun androidHdLoginEndpoints_useAndroidHdAppKeyHeader() {
        assertEquals(
            "android_hd",
            NetworkModule.resolveAndroidHdLoginAppKeyHeader("/x/passport-login/sms/send")
        )
        assertEquals(
            "android_hd",
            NetworkModule.resolveAndroidHdLoginAppKeyHeader("/x/passport-login/login/sms")
        )
        assertEquals(
            "android_hd",
            NetworkModule.resolveAndroidHdLoginAppKeyHeader("/x/passport-login/oauth2/login")
        )
        assertEquals(
            "android_hd",
            NetworkModule.resolveAndroidHdLoginAppKeyHeader("/x/safecenter/common/sms/send")
        )
        assertEquals(
            "android_hd",
            NetworkModule.resolveAndroidHdLoginAppKeyHeader("/x/safecenter/login/tel/verify")
        )
        assertNull(NetworkModule.resolveAndroidHdLoginAppKeyHeader("/x/web-interface/nav"))
    }

    @Test
    fun forcedCookieHeaderReplacesJarCookieAfterBridge() {
        val request = okhttp3.Request.Builder()
            .url("https://api.bilibili.com/x/web-interface/nav")
            .header("Cookie", "buvid3=from-jar")
            .header(FORCE_COOKIE_HEADER, "SESSDATA=imported; bili_jct=csrf")
            .build()

        val applied = applyForcedCookieHeader(request)
        assertEquals("SESSDATA=imported; bili_jct=csrf", applied.header("Cookie"))
        assertNull(applied.header(FORCE_COOKIE_HEADER))
        // 没有 FORCE 头时原样返回入参，不改写 Cookie（ApiClient.kt:46-47 的 ?: return request）。
        val plain = request.newBuilder().removeHeader(FORCE_COOKIE_HEADER).build()
        assertSame(plain, applyForcedCookieHeader(plain))
    }
}
