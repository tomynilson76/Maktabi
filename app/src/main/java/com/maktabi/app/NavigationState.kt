package com.maktabi.app

/**
 * Navigation state extracted from MainActivity: current page plus history stack.
 */
class NavigationState(initialPage: String = "dashboard") {
    var currentPage: String = initialPage
    val pageHistory = mutableListOf<String>()

    fun reset(page: String) {
        currentPage = page
        pageHistory.clear()
    }
}
