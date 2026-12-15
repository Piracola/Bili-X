package com.android.bilix.app.core.network.grpc

import com.android.bilix.app.core.store.TokenManager
import com.android.bilix.app.data.model.response.ArchiveMajor
import com.android.bilix.app.data.model.response.ArticleMajor
import com.android.bilix.app.data.model.response.CommonMajor
import com.android.bilix.app.data.model.response.DynamicAuthorModule
import com.android.bilix.app.data.model.response.DynamicContentModule
import com.android.bilix.app.data.model.response.DynamicDesc
import com.android.bilix.app.data.model.response.DynamicItem
import com.android.bilix.app.data.model.response.DynamicMajor
import com.android.bilix.app.data.model.response.DynamicModules
import com.android.bilix.app.data.model.response.DynamicTagModule
import com.android.bilix.app.data.model.response.LiveMajor
import com.android.bilix.app.data.model.response.LiveRcmdMajor
import com.android.bilix.app.data.model.response.MedialistMajor
import com.android.bilix.app.data.model.response.MusicMajor
import com.android.bilix.app.data.model.response.OpusMajor
import com.android.bilix.app.data.model.response.OpusSummary
import com.android.bilix.app.data.model.response.SubscriptionNewMajor
import com.android.bilix.app.data.model.response.UgcSeasonMajor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Notification metadata only; opening a card loads its full detail through the existing UI route. */
data class DynamicPersonalFeedPage(
    val items: List<DynamicItem> = emptyList(),
    val offset: String = "",
    val hasMore: Boolean = false,
)

object DynamicPersonalFeedApi {
    private const val PATH = "/bilibili.app.dynamic.v2.Dynamic/DynAllPersonal"

    suspend fun load(hostUid: Long, offset: String = "", page: Int = 1): DynamicPersonalFeedPage =
        withContext(Dispatchers.IO) {
            check(!TokenManager.accessTokenCache.isNullOrBlank()) { "动态预加载需要 App 登录授权，网页 Cookie 不能替代" }
            parseDynamicPersonalFeedReply(BiliGrpcClient.requestCancellable(PATH, buildDynamicPersonalFeedRequest(hostUid, offset, page)))
        }
}

internal fun buildDynamicPersonalFeedRequest(hostUid: Long, offset: String, page: Int): ByteArray {
    require(hostUid > 0L && page > 0)
    return ProtoWire.message(
        ProtoWire.int64(1, hostUid),
        ProtoWire.string(2, offset),
        ProtoWire.int32(3, page),
        // Ordinary proto3 int32 defaults to zero: never omit this field, even on later pages.
        ProtoWire.int32(4, 1),
        ProtoWire.int32(6, 8),
    )
}

internal fun parseDynamicPersonalFeedReply(bytes: ByteArray): DynamicPersonalFeedPage {
    val items = ArrayList<DynamicItem>()
    var offset = ""
    var hasMore = false
    for (field in ProtoWire.parseFields(bytes)) {
        when (field.number) {
            1 -> if (field.wireType == ProtoWire.WIRE_LENGTH_DELIMITED) {
                parsePersonalDynamicItem(field.bytes)?.let(items::add)
            }
            2 -> offset = ProtoWire.stringValue(field)
            3 -> hasMore = field.varint != 0L
            // Field 4 is the token submitted by DynAllUpdOffset, not a committed read watermark.
            // Background polling must neither submit it nor use it to suppress or clear notices.
        }
    }
    check(!hasMore || offset.isNotBlank()) { "动态预加载分页游标为空" }
    return DynamicPersonalFeedPage(items, offset, hasMore)
}

private fun parsePersonalDynamicItem(bytes: ByteArray, depth: Int = 0): DynamicItem? {
    check(depth < 16) { "动态转发层级过深" }
    val fields = ProtoWire.parseFields(bytes)
    val extend = fields.wireMessage(4)
    val id = extend.wireText(1)
    if (id.isEmpty() || id.all { it == '0' } || id.any { it !in '0'..'9' }) return null
    val cardType = fields.wireInteger(1).toInt()
    var author: DynamicAuthorModule? = null
    var desc: DynamicDesc? = null
    var major: DynamicMajor? = null
    var original: DynamicItem? = null
    var pinned = false
    var visible = cardType != 0 && cardType != 5 && cardType != 15 && cardType != 19
    for (field in fields) {
        if (field.number != 3 || field.wireType != ProtoWire.WIRE_LENGTH_DELIMITED) continue
        val module = ProtoWire.parseFields(field.bytes)
        for (part in module) {
            when (part.number) {
                2 -> {
                    val data = ProtoWire.parseFields(part.bytes)
                    val user = data.wireMessage(3)
                    author = DynamicAuthorModule(
                        mid = data.wireInteger(1).takeIf { it > 0L } ?: user.wireInteger(1),
                        name = user.wireText(2), face = user.wireText(3), pub_time = data.wireText(2),
                        // attend=0 is an incidental default outside the likes list, not "unfollowed".
                    )
                    pinned = pinned || data.wireInteger(13) != 0L
                }
                4 -> {
                    val data = ProtoWire.parseFields(part.bytes)
                    desc = DynamicDesc(data.wireText(3).ifBlank { data.descriptions(1) })
                }
                5 -> {
                    val media = ProtoWire.parseFields(part.bytes)
                    for (entry in media) {
                        if (entry.wireType != ProtoWire.WIRE_LENGTH_DELIMITED) continue
                        val data = when (entry.number) {
                            2, 3, 6, 8, 9, 10, 11, 12, 15, 16, 17 -> ProtoWire.parseFields(entry.bytes)
                            else -> continue
                        }
                        when (entry.number) {
                            2 -> {
                                val archive = ArchiveMajor(
                                    aid = data.wireInteger(7).takeIf { it > 0L }?.toString().orEmpty(),
                                    bvid = data.wireText(26), title = data.wireText(1), cover = data.wireText(2),
                                    jump_url = data.wireText(21).ifBlank { data.wireText(3) },
                                    epid = data.wireInteger(16), season_id = data.wireInteger(18),
                                )
                                major = if (data.wireInteger(14) != 0L) {
                                    DynamicMajor(type = "MAJOR_TYPE_PGC", pgc = archive)
                                } else DynamicMajor(type = "MAJOR_TYPE_ARCHIVE", archive = archive)
                            }
                            3 -> major = DynamicMajor(type = "MAJOR_TYPE_PGC", pgc = ArchiveMajor(
                                aid = data.wireInteger(10).takeIf { it > 0L }?.toString().orEmpty(),
                                title = data.wireText(1), cover = data.wireText(2),
                                jump_url = data.wireText(20).ifBlank { data.wireText(3) },
                                epid = data.wireInteger(9), season_id = data.wireInteger(8),
                            ))
                            6 -> data.firstOrNull { it.number == 1 }?.let {
                                original = parsePersonalDynamicItem(it.bytes, depth + 1)
                            }
                            8 -> major = DynamicMajor(type = "MAJOR_TYPE_ARTICLE", article = ArticleMajor(
                                id = data.wireInteger(1), jump_url = data.wireText(2), title = data.wireText(3), desc = data.wireText(4),
                            ))
                            9 -> major = DynamicMajor(type = "MAJOR_TYPE_MUSIC", music = MusicMajor(
                                id = data.wireInteger(1).toString(), jump_url = data.wireText(2), title = data.wireText(4), cover = data.wireText(5),
                            ))
                            10 -> major = DynamicMajor(type = "MAJOR_TYPE_COMMON", common = CommonMajor(
                                id = data.wireInteger(1).toString(), jump_url = data.wireText(2), title = data.wireText(3),
                                desc = data.wireText(4), cover = data.wireText(5),
                            ))
                            11 -> major = DynamicMajor(type = "MAJOR_TYPE_LIVE", live = LiveMajor(
                                id = data.wireInteger(1).toString(), jump_url = data.wireText(2), title = data.wireText(3),
                                cover = data.wireText(4), live_state = data.wireInteger(7).toInt(),
                            ))
                            12 -> major = DynamicMajor(type = "MAJOR_TYPE_MEDIALIST", medialist = MedialistMajor(
                                id = data.wireInteger(1).toString(), jump_url = data.wireText(2), title = data.wireText(3),
                                sub_title = data.wireText(4), cover = data.wireText(5),
                            ))
                            15 -> major = DynamicMajor(type = "MAJOR_TYPE_LIVE_RCMD", live_rcmd = LiveRcmdMajor(data.wireText(1)))
                            16 -> major = DynamicMajor(type = "MAJOR_TYPE_UGC_SEASON", ugc_season = UgcSeasonMajor(
                                aid = data.wireInteger(11), id = data.wireInteger(7), title = data.wireText(1), cover = data.wireText(2),
                                jump_url = data.wireText(15).ifBlank { data.wireText(3) },
                            ))
                            17 -> data.firstOrNull { it.number == 3 }?.let {
                                major = DynamicMajor(type = "MAJOR_TYPE_SUBSCRIPTION_NEW", subscription_new =
                                    SubscriptionNewMajor(LiveRcmdMajor(ProtoWire.parseFields(it.bytes).wireText(1))))
                            }
                        }
                    }
                }
                13 -> if (author == null) {
                    val data = ProtoWire.parseFields(part.bytes)
                    author = DynamicAuthorModule(mid = data.wireInteger(3), name = extend.wireText(4),
                        face = data.wireText(6), pub_time = data.wireText(4))
                }
                14, 15, 16, 33 -> visible = false
                25 -> pinned = pinned || ProtoWire.parseFields(part.bytes).wireText(1) == "置顶"
                30 -> {
                    val data = ProtoWire.parseFields(part.bytes)
                    val title = data.firstOrNull { it.number == 1 }?.let { paragraphText(it.bytes) }.orEmpty()
                    val summary = data.firstOrNull { it.number == 2 }?.let { paragraphText(it.bytes) }.orEmpty()
                    major = DynamicMajor(type = "MAJOR_TYPE_OPUS", opus = OpusMajor(title = title.takeIf { it.isNotBlank() },
                        summary = OpusSummary(summary)))
                    if (desc?.text.isNullOrBlank() && summary.isNotBlank()) desc = DynamicDesc(summary)
                }
            }
        }
    }
    if (author == null && extend.wireInteger(14) > 0L) author = DynamicAuthorModule(mid = extend.wireInteger(14))
    if (desc?.text.isNullOrBlank()) extend.descriptions(7).takeIf { it.isNotBlank() }?.let { desc = DynamicDesc(it) }
    val originalId = extend.wireText(3)
    if (original == null && originalId.isNotEmpty() && originalId.any { it != '0' } && originalId.all { it in '0'..'9' }) {
        // Folded/deleted sources can expose only their real ID and Extend metadata.
        original = DynamicItem(id_str = originalId, type = personalDynamicType(extend.wireInteger(8).toInt()),
            modules = DynamicModules(module_dynamic = DynamicContentModule(desc = DynamicDesc(extend.descriptions(6)))))
    }
    return DynamicItem(
        id_str = id, type = personalDynamicType(cardType), visible = visible,
        modules = DynamicModules(module_author = author, module_dynamic = DynamicContentModule(desc = desc, major = major),
            module_tag = if (pinned) DynamicTagModule("置顶") else null),
        orig = original,
    )
}

private fun paragraphText(bytes: ByteArray): String {
    val text = ProtoWire.parseFields(bytes).wireMessage(3)
    return buildString {
        for (field in text) {
            if (field.number != 1 || field.wireType != ProtoWire.WIRE_LENGTH_DELIMITED) continue
            val node = ProtoWire.parseFields(field.bytes)
            append(node.wireText(2).ifBlank { node.wireMessage(3).wireText(1) })
        }
    }
}

private fun List<ProtoWire.Field>.descriptions(number: Int): String = buildString {
    for (field in this@descriptions) {
        if (field.number == number && field.wireType == ProtoWire.WIRE_LENGTH_DELIMITED) {
            val description = ProtoWire.parseFields(field.bytes)
            append(description.wireText(1).ifBlank { description.wireText(10) })
        }
    }
}

private fun personalDynamicType(type: Int): String = when (type) {
    1 -> "DYNAMIC_TYPE_FORWARD"
    2 -> "DYNAMIC_TYPE_AV"
    3 -> "DYNAMIC_TYPE_PGC"
    4 -> "DYNAMIC_TYPE_COURSES_SEASON"
    6 -> "DYNAMIC_TYPE_WORD"
    7 -> "DYNAMIC_TYPE_DRAW"
    8 -> "DYNAMIC_TYPE_ARTICLE"
    9 -> "DYNAMIC_TYPE_MUSIC"
    10 -> "DYNAMIC_TYPE_COMMON_SQUARE"
    11 -> "DYNAMIC_TYPE_COMMON_VERTICAL"
    12 -> "DYNAMIC_TYPE_LIVE"
    13 -> "DYNAMIC_TYPE_MEDIALIST"
    14 -> "DYNAMIC_TYPE_COURSES_SEASON"
    15 -> "DYNAMIC_TYPE_AD"
    18 -> "DYNAMIC_TYPE_LIVE_RCMD"
    19 -> "DYNAMIC_TYPE_BANNER"
    20 -> "DYNAMIC_TYPE_UGC_SEASON"
    21 -> "DYNAMIC_TYPE_SUBSCRIPTION_NEW"
    else -> type.toString()
}
