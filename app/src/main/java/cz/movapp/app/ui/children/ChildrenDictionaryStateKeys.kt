package cz.movapp.app.ui.children

import cz.movapp.android.DataStoreKey

class ChildrenDictionaryStateKeys {
    companion object{
        val SCROLL_POSITIONS =
            DataStoreKey<Int>("Children.scrollPositions", Int::class.javaObjectType)
    }
}