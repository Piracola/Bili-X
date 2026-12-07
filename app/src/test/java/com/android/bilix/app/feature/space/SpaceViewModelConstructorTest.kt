package com.android.bilix.app.feature.space

import kotlin.test.Test
import kotlin.test.assertNotNull

class SpaceViewModelConstructorTest {
    @Test
    fun supportsMiuixEntryDefaultViewModelFactory() {
        assertNotNull(SpaceViewModel::class.java.getConstructor())
    }
}
