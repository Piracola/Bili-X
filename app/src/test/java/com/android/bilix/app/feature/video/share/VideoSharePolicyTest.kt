package com.android.bilix.app.feature.video.share

import com.android.bilix.app.data.model.response.FollowingUser
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class VideoSharePolicyTest {

    @Test
    fun buildVideoSharePayload_outputsTitleUrlAndText() {
        val payload = buildVideoSharePayload(
            title = " Uzi回应送老婆贵价项链 ",
            bvid = " BV1aRG46aEnz ",
            coverUrl = " https://i0.hdslb.com/bfs/archive/test.jpg ",
            upName = " 鹿乃ちゃん ",
            playCountText = " 36.3万 ",
        )

        assertEquals("Uzi回应送老婆贵价项链", payload.title)
        assertEquals("BV1aRG46aEnz", payload.bvid)
        assertEquals("https://i0.hdslb.com/bfs/archive/test.jpg", payload.coverUrl)
        assertEquals("https://www.bilibili.com/video/BV1aRG46aEnz", payload.url)
        assertEquals(
            "【Uzi回应送老婆贵价项链】\nhttps://www.bilibili.com/video/BV1aRG46aEnz",
            payload.text
        )
        assertEquals("鹿乃ちゃん", payload.upName)
        assertEquals("36.3万", payload.playCountText)
        assertEquals("UP主：鹿乃ちゃん  ·  播放：36.3万", resolveVideoShareCardMetaLine(payload))
    }

    @Test
    fun resolveVideoShareCardMetaLine_omitsMissingFields() {
        assertEquals(
            "UP主：测试",
            resolveVideoShareCardMetaLine(
                buildVideoSharePayload(title = "标题", bvid = "BV1", upName = "测试")
            )
        )
        assertEquals(
            "",
            resolveVideoShareCardMetaLine(
                buildVideoSharePayload(title = "标题", bvid = "BV1")
            )
        )
    }

    @Test
    fun videoShareStyle_defaultsToLinkAndCard() {
        assertEquals(VideoShareStyle.LINK, VideoShareStyle.valueOf("LINK"))
        assertEquals(VideoShareStyle.CARD, VideoShareStyle.valueOf("CARD"))
    }

    @Test
    fun videoShareTarget_mapsWechatAndQqPackages() {
        assertNull(VideoShareTarget.BILIBILI_FRIENDS.packageName)
        assertEquals("com.tencent.mm", VideoShareTarget.WECHAT.packageName)
        assertEquals("com.tencent.mobileqq", VideoShareTarget.QQ.packageName)
        assertNull(VideoShareTarget.COPY_LINK.packageName)
        assertNull(VideoShareTarget.MORE.packageName)
    }

    @Test
    fun shareRecipientsContainOnlySelectedFollowedPeopleOnce() {
        val followings = listOf(
            FollowingUser(mid = 21, uname = "甲"),
            FollowingUser(mid = 22, uname = "乙"),
            FollowingUser(mid = 21, uname = "甲"),
            FollowingUser(mid = 0),
        )

        assertEquals(
            listOf(21L, 22L),
            resolveVideoShareRecipientIds(setOf(21L, 22L, 99L, 0L), followings, selfMid = 99L),
        )
        assertEquals(
            listOf(21L),
            resolveVideoShareRecipientIds(setOf(21L, 22L), followings, selfMid = 22L),
        )
    }

    @Test
    fun resolveVideoShareCardFileName_prefersSanitizedTitle() {
        assertEquals(
            "BiliPai_share_card_Uzi回应送老婆贵价项链.jpg",
            resolveVideoShareCardFileName(
                buildVideoSharePayload(title = "Uzi回应送老婆贵价项链", bvid = "BV1aRG46aEnz")
            )
        )
        assertEquals(
            "BiliPai_share_card_鹿乃_翻唱《_我、和我们_》.jpg",
            resolveVideoShareCardFileName(
                buildVideoSharePayload(title = "鹿乃 翻唱《 我、和我们 》", bvid = "BV1")
            )
        )
    }

    @Test
    fun resolvePreferredShareActivity_prefersQqFriendOverUtilities() {
        val picked = resolvePreferredShareActivity(
            listOf(
                ShareActivityCandidate(
                    packageName = QQ_PACKAGE_NAME,
                    className = "com.tencent.mobileqq.activity.FavoriteActivity",
                    label = "保存到QQ收藏",
                ),
                ShareActivityCandidate(
                    packageName = QQ_PACKAGE_NAME,
                    className = "com.tencent.mobileqq.activity.JumpActivity",
                    label = "发送给好友",
                ),
                ShareActivityCandidate(
                    packageName = QQ_PACKAGE_NAME,
                    className = "com.tencent.mobileqq.activity.QfileJumpActivity",
                    label = "发送到我的电脑",
                ),
                ShareActivityCandidate(
                    packageName = QQ_PACKAGE_NAME,
                    className = "com.tencent.mobileqq.flash.FlashTransferActivity",
                    label = "QQ闪传·大文件无损传",
                ),
            )
        )

        assertEquals("发送给好友", picked?.label)
        assertEquals("com.tencent.mobileqq.activity.JumpActivity", picked?.className)
    }

    @Test
    fun resolvePreferredShareActivity_prefersWeChatSendToFriend() {
        val picked = resolvePreferredShareActivity(
            listOf(
                ShareActivityCandidate(
                    packageName = WECHAT_PACKAGE_NAME,
                    className = "com.tencent.mm.ui.tools.AddFavoriteUI",
                    label = "添加到微信收藏",
                ),
                ShareActivityCandidate(
                    packageName = WECHAT_PACKAGE_NAME,
                    className = "com.tencent.mm.ui.tools.ShareImgUI",
                    label = "发送给朋友",
                ),
            )
        )

        assertEquals("com.tencent.mm.ui.tools.ShareImgUI", picked?.className)
    }

    @Test
    fun resolvePreferredShareActivity_returnsNullWhenOnlyExcludedEntries() {
        assertNull(
            resolvePreferredShareActivity(
                listOf(
                    ShareActivityCandidate(
                        packageName = WECHAT_PACKAGE_NAME,
                        className = "com.tencent.mm.ui.tools.AddFavoriteUI",
                        label = "添加到微信收藏",
                    ),
                )
            )
        )
    }

    @Test
    fun scoreShareActivityCandidate_excludesFavoriteTimelineAndFlashEntries() {
        assertEquals(
            0,
            scoreShareActivityCandidate(
                ShareActivityCandidate(QQ_PACKAGE_NAME, "com.tencent.mobileqq.activity.FavoriteActivity", "保存到QQ收藏")
            )
        )
        assertEquals(
            0,
            scoreShareActivityCandidate(
                ShareActivityCandidate(WECHAT_PACKAGE_NAME, "com.tencent.mm.ui.tools.SendToTimeLineUI", "分享到朋友圈")
            )
        )
        assertEquals(
            0,
            scoreShareActivityCandidate(
                ShareActivityCandidate(QQ_PACKAGE_NAME, "com.tencent.mobileqq.flash.FlashTransferActivity", "QQ闪传")
            )
        )
    }
}
