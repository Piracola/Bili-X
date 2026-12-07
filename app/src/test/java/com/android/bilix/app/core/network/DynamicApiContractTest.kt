package com.android.bilix.app.core.network

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.QueryMap

class DynamicApiContractTest {
    @Test
    fun dynamicThumbRequest_defaultsMatchDesktopWebClient() {
        val request = DynamicThumbRequest(dyn_id_str = "123", up = 1)

        assertEquals("333.1369.0.0", request.spmid)
        assertEquals("333.999.0.0", request.from_spmid)
    }

    @Test
    fun dynamicDeleteRequest_omitsNullOptionalFields() {
        val request = DynamicDeleteRequest(dyn_id_str = "1063487284684259332")
        val json = Json.encodeToString(request)

        assertTrue(json.contains("\"dyn_id_str\":\"1063487284684259332\""))
        assertFalse(json.contains("dyn_type"))
        assertFalse(json.contains("rid_str"))
    }

    @Test
    fun dynamicDeleteRequest_keepsDeleteMenuParamsWhenProvided() {
        val request = DynamicDeleteRequest(
            dyn_id_str = "1063487284684259332",
            dyn_type = 1,
            rid_str = "1063487284684259332"
        )
        val json = Json.encodeToString(request)

        assertTrue(json.contains("\"dyn_id_str\":\"1063487284684259332\""))
        assertTrue(json.contains("\"dyn_type\":1"))
        assertTrue(json.contains("\"rid_str\":\"1063487284684259332\""))
    }

    @Test
    fun buildDynamicRepostRequest_emptyContentMatchesWebRepostPayload() {
        val request = buildDynamicRepostRequest(dynamicId = "977045888118554640", content = "")
        val json = Json.encodeToString(request)

        assertEquals("977045888118554640", request.web_repost_src.dyn_id_str)
        assertEquals(4, request.dyn_req.scene)
        assertTrue(request.dyn_req.content.contents.isEmpty())
        assertTrue(json.contains("\"scene\":4"))
        assertTrue(json.contains("\"attach_card\":null"))
    }

    @Test
    fun buildDynamicRepostRequest_textContentUsesPlainTextContentItem() {
        val request = buildDynamicRepostRequest(
            dynamicId = "977045888118554640",
            content = "转发动态"
        )
        val contentItem = request.dyn_req.content.contents.single()
        val json = Json.encodeToString(request)

        assertEquals("转发动态", contentItem.raw_text)
        assertEquals(1, contentItem.type)
        assertEquals("", contentItem.biz_id)
        assertTrue(json.contains("\"scene\":4"))
        assertTrue(json.contains("\"type\":1"))
        assertTrue(json.contains("\"biz_id\":\"\""))
    }

    @Test
    fun favoriteFolderDynamicRequest_usesBiliPaiResourcePayload() {
        val request = buildFavoriteFolderDynamicRequest(
            mediaId = 12345L,
            content = "分享收藏夹",
        )

        assertEquals(5, request.dyn_req.scene)
        assertEquals(null, request.web_repost_src.dyn_id_str)
        assertEquals(4300, request.web_repost_src.revs_id?.dyn_type)
        assertEquals(12345L, request.web_repost_src.revs_id?.rid)
        assertEquals("分享收藏夹", request.dyn_req.content.contents.single().raw_text)
    }

    @Test
    fun dynamicDetailFeatures_includeOnlyFansDetailFlagsFromApiDocs() {
        assertTrue(DYNAMIC_DETAIL_FEATURES.contains("commentsNewVersion"))
        assertTrue(DYNAMIC_DETAIL_FEATURES.contains("onlyfansAssetsV2"))
        assertTrue(DYNAMIC_DETAIL_FEATURES.contains("onlyfansQaCard"))
        assertTrue(DYNAMIC_DETAIL_FEATURES.contains("endFooterHidden"))
    }

    @Test
    fun dynamicFeedFeatures_includeChargingVideoCardFromApiDocs() {
        assertTrue(DYNAMIC_FEED_FEATURES.contains("listOnlyfans"))
        assertTrue(DYNAMIC_FEED_FEATURES.contains("onlyfansAssetsV2"))
        assertTrue(DYNAMIC_FEED_FEATURES.contains("onlyfansQaCard"))
    }
}
