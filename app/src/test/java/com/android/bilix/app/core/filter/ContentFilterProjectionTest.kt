package com.android.bilix.app.core.filter

import com.android.bilix.app.core.store.ContentFilterScope
import com.android.bilix.app.core.store.ContentFilterSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ContentFilterProjectionTest {
    @Test
    fun changingAndRemovingRulesUpdatesLoadedContentWithoutMutatingSource() = runTest {
        val source = MutableStateFlow(listOf("正常内容", "剧透内容"))
        val rules = MutableStateFlow(ContentFilterSnapshot(keywordFilteringEnabled = true, scopes = setOf(ContentFilterScope.VIDEO)))
        val displayed = source.contentFiltered(backgroundScope, rules, StandardTestDispatcher(testScheduler)) { items, snapshot ->
            items.filterNot { snapshot.blocksText(it, ContentFilterScope.VIDEO) }
        }
        runCurrent()
        rules.value = rules.value.copy(keywords = listOf("剧透"))
        runCurrent()
        assertEquals(listOf("正常内容"), displayed.value)
        assertEquals(listOf("正常内容", "剧透内容"), source.value)
        rules.value = rules.value.copy(keywords = emptyList())
        runCurrent()
        assertEquals(source.value, displayed.value)
        source.value = listOf("另一个视频")
        runCurrent()
        assertEquals(listOf("另一个视频"), displayed.value)
    }

    @Test
    fun slowOldProjectionCannotReplaceNewRulesOrNewContent() = runTest {
        val source = MutableStateFlow(listOf("旧视频"))
        val rules = MutableStateFlow(ContentFilterSnapshot(keywords = listOf("旧")))
        val displayed = source.contentFiltered(backgroundScope, rules, StandardTestDispatcher(testScheduler)) { items, snapshot ->
            if (snapshot.keywords == listOf("旧")) delay(1_000)
            items.filterNot { item -> snapshot.keywords.any { item.contains(it) } }
        }
        runCurrent()
        source.value = listOf("新视频", "隐藏内容")
        rules.value = rules.value.copy(keywords = listOf("隐藏"))
        runCurrent()
        assertEquals(listOf("新视频"), displayed.value)
        advanceTimeBy(2_000)
        runCurrent()
        assertEquals(listOf("新视频"), displayed.value)
    }
    @Test
    fun nullRulesProjectLoadedContentInsteadOfFreezingIt() = runTest {
        val source = MutableStateFlow(listOf("正常内容", "普通回复"))
        val rules = MutableStateFlow<ContentFilterSnapshot?>(null)
        val displayed = source.contentFiltered(backgroundScope, rules, StandardTestDispatcher(testScheduler)) { items, snapshot ->
            if (snapshot.hideAiReplies) items.filterNot { it == "普通回复" } else items
        }
        runCurrent()
        assertEquals(source.value, displayed.value)
        source.value = listOf("新内容")
        runCurrent()
        assertEquals(listOf("新内容"), displayed.value)
    }

    @Test
    fun nullRulesFallBackToUnfilteredSnapshotSoAiRepliesAreNotFolded() = runTest {
        val source = MutableStateFlow(listOf("AI 回复", "普通回复"))
        val displayed = source.contentFiltered(
            scope = backgroundScope,
            rules = flowOf(null as ContentFilterSnapshot?),
            dispatcher = UnconfinedTestDispatcher(testScheduler),
        ) { items, snapshot -> if (snapshot.hideAiReplies) items.filterNot { it == "AI 回复" } else items }
        runCurrent()
        assertEquals(listOf("AI 回复", "普通回复"), displayed.value)
    }

    @Test
    fun dispatcherHookDrivesProjectionWhenCallerOmitsIt() = runTest {
        ContentFilterDispatcher.projection = UnconfinedTestDispatcher(testScheduler)
        try {
            val source = MutableStateFlow(listOf("内容"))
            val displayed = source.contentFiltered(backgroundScope, flowOf(null as ContentFilterSnapshot?)) { items, _ -> items }
            runCurrent()
            assertEquals(listOf("内容"), displayed.value)
        } finally {
            ContentFilterDispatcher.projection = Dispatchers.Default
        }
    }
}
