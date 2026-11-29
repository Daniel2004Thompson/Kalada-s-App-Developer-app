package com.example.ui.navigation

object Routes {
    const val AUTH = "auth"
    const val PROJECTS = "projects"
    const val NEW_PROJECT = "new_project"
    const val CREDITS = "credits"
    const val SETTINGS = "settings"
    const val PROGRESS = "progress/{projectId}"
    const val PROJECT_DETAIL = "project/{projectId}"

    fun progress(projectId: String): String = "progress/$projectId"
    fun projectDetail(projectId: String): String = "project/$projectId"
}
