package com.jack.leaning.eventjumpplugin

import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.ui.popup.PopupStep
import com.intellij.openapi.ui.popup.util.BaseListPopupStep
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiMethod
import javax.swing.Icon

/**
 * 事件处理器列表弹窗步骤
 */
class EventHandlersListPopupStep(
    private val eventHandlers: List<PsiElement>,
    private val project: com.intellij.openapi.project.Project
) : BaseListPopupStep<PsiElement>("选择事件处理器", eventHandlers) {
    
    override fun getTextFor(value: PsiElement): String {
        return when (value) {
            is PsiMethod -> {
                val className = value.containingClass?.name ?: "Unknown"
                val methodName = value.name
                val parameterCount = value.parameterList.parametersCount
                "$className.$methodName($parameterCount 参数)"
            }
            else -> value.text
        }
    }
    
    override fun getIconFor(value: PsiElement): Icon? {
        return when (value) {
            is PsiMethod -> com.intellij.icons.AllIcons.Nodes.Method
            else -> com.intellij.icons.AllIcons.Nodes.Class
        }
    }
    
    override fun onChosen(selectedValue: PsiElement?, finalChoice: Boolean): PopupStep<*>? {
        if (selectedValue != null && finalChoice) {
            navigateToElement(selectedValue)
        }
        return null
    }
    
    /**
     * 导航到指定元素
     */
    private fun navigateToElement(element: PsiElement) {
        try {
            val file = element.containingFile ?: return
            val virtualFile = file.virtualFile ?: return
            
            val fileEditorManager = FileEditorManager.getInstance(project)
            val offset = element.textRange.startOffset
            
            val openedEditor = fileEditorManager.openTextEditor(
                OpenFileDescriptor(project, virtualFile, offset), true
            )
            
            openedEditor?.let {
                it.caretModel.moveToOffset(offset)
                it.scrollingModel.scrollToCaret(com.intellij.openapi.editor.ScrollType.CENTER)
                it.selectionModel.removeSelection()
            }
        } catch (e: Exception) {
            // 静默处理异常
        }
    }
}
