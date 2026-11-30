package org.example.reflexarchkmp.core.navigation

import kotlinx.serialization.json.JsonObject
import org.example.reflexarchkmp.core.introspection.Introspectable
import org.example.reflexarchkmp.core.introspection.IntrospectionAction
import org.example.reflexarchkmp.core.introspection.IntrospectionNodeData
import org.example.reflexarchkmp.core.repository.NoteRepository
import org.example.reflexarchkmp.core.vm.NoteDetailViewModel
import org.example.reflexarchkmp.core.vm.NotesListViewModel

class AppNavigator(
    private val repository: NoteRepository,
) : Introspectable {

    private val listViewModel = NotesListViewModel(
        repository = repository,
        onNavigateToCreate = { pushDetail(noteId = null) },
        onNavigateToEdit = { id -> pushDetail(noteId = id) },
    )

    private var activeDetail: NoteDetailViewModel? = null

    private fun pushDetail(noteId: String?) {
        activeDetail = NoteDetailViewModel(
            repository = repository,
            noteId = noteId,
            onNavigateBack = { popDetail() },
        )
    }

    private fun popDetail() {
        activeDetail = null
        listViewModel.refresh()
    }

    override fun introspect(): IntrospectionNodeData {
        val detail = activeDetail
        return if (detail != null) {
            val base = detail.introspect()
            base.copy(actions = base.actions + IntrospectionAction("goBack"))
        } else {
            listViewModel.introspect()
        }
    }

    override fun dispatch(action: String, payload: JsonObject?): Boolean {
        val detail = activeDetail
        if (detail != null) {
            if (action == "goBack") {
                popDetail()
                return true
            }
            return detail.dispatch(action, payload)
        }
        return listViewModel.dispatch(action, payload)
    }
}
