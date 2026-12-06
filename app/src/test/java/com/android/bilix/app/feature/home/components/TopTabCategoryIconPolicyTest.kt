package com.android.bilix.app.feature.home.components

import com.android.bilix.app.core.ui.icons.Icons
import com.android.bilix.app.core.ui.icons.rounded.GridView
import com.android.bilix.app.core.ui.icons.rounded.CollectionsBookmark
import com.android.bilix.app.core.ui.icons.rounded.Home
import com.android.bilix.app.core.ui.icons.rounded.LiveTv
import com.android.bilix.app.core.ui.icons.rounded.Memory
import com.android.bilix.app.core.ui.icons.rounded.People
import com.android.bilix.app.core.ui.icons.rounded.School
import com.android.bilix.app.core.ui.icons.rounded.SportsEsports
import com.android.bilix.app.core.ui.icons.rounded.Whatshot
import kotlin.test.Test
import kotlin.test.assertEquals

class TopTabCategoryIconPolicyTest {

    @Test
    fun `top category tabs use Material Rounded icons for every supported category`() {
        assertEquals(Icons.Rounded.Home, resolveTopTabMaterialIcon("RECOMMEND"))
        assertEquals(Icons.Rounded.People, resolveTopTabMaterialIcon("FOLLOW"))
        assertEquals(Icons.Rounded.Whatshot, resolveTopTabMaterialIcon("POPULAR"))
        assertEquals(Icons.Rounded.CollectionsBookmark, resolveTopTabMaterialIcon("ANIME"))
        assertEquals(Icons.Rounded.LiveTv, resolveTopTabMaterialIcon("LIVE"))
        assertEquals(Icons.Rounded.SportsEsports, resolveTopTabMaterialIcon("GAME"))
        assertEquals(Icons.Rounded.School, resolveTopTabMaterialIcon("KNOWLEDGE"))
        assertEquals(Icons.Rounded.Memory, resolveTopTabMaterialIcon("TECH"))
    }

    @Test
    fun `partition and unknown categories use the shared grid fallback`() {
        assertEquals(Icons.Rounded.GridView, resolveTopTabMaterialIcon("PARTITION"))
        assertEquals(Icons.Rounded.GridView, resolveTopTabMaterialIcon("未知栏目"))
    }
}
