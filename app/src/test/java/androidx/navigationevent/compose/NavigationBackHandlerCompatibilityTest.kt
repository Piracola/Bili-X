package androidx.navigationevent.compose

import kotlin.test.Test
import kotlin.test.assertTrue

class NavigationBackHandlerCompatibilityTest {

    // 原来这里还有一条 assertsLegacyNavigation3BackHandlerAbi：它要求应用自带的 legacy ABI 桥
    // （双 Function0、不带 boolean）还在，但那个桥在 89d2f849d（迁移到 Miuix 自带 navigationevent）
    // 时已整份删除，库里 1.0.0 / 1.2.0 也从来没有过这个重载 —— 前提已不成立，
    // 属于「守着一个已经不存在的东西」的假守卫，已删除。
    // App 真正依赖的形状由下面的 retainsMiuixShortCallbackBackHandlerAbi 继续守着。

    @Test
    fun retainsMiuixShortCallbackBackHandlerAbi() {
        val miuixParameterTypes = listOf(
            "androidx.navigationevent.compose.NavigationEventState",
            "boolean",
            "kotlin.jvm.functions.Function0",
            "kotlin.jvm.functions.Function0",
            "androidx.compose.runtime.Composer",
            "int",
            "int",
        )

        val hasMiuixBridge = Class.forName(
            "androidx.navigationevent.compose.NavigationEventHandlerKt"
        ).declaredMethods.any { method ->
            method.name == "NavigationBackHandler" &&
                method.parameterTypes.map { it.name } == miuixParameterTypes
        }

        assertTrue(hasMiuixBridge)
    }

}
