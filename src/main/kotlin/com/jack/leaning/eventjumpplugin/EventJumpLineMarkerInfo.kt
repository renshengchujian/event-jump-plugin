package com.jack.leaning.eventjumpplugin

import com.intellij.codeInsight.daemon.LineMarkerInfo
import com.intellij.openapi.editor.markup.GutterIconRenderer
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.psi.*
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.search.searches.ReferencesSearch
import com.intellij.psi.util.PsiTreeUtil

/**
 * 事件跳转行标记信息
 */
class EventJumpLineMarkerInfo(
    private val identifier: PsiIdentifier
) : LineMarkerInfo<PsiIdentifier>(
    identifier,
    identifier.textRange,
    com.intellij.openapi.util.IconLoader.getIcon("/icons/event-jump.svg", EventJumpLineMarkerInfo::class.java),
    { "Event: ${identifier.text}" },
    { _, e -> 
        // 直接调用SpringEventJumpAction
        val project = identifier.project
        if (project != null) {
            // 创建SpringEventJumpAction实例并执行
            val action = SpringEventJumpAction()
            val actionEvent = createActionEvent(identifier, project)
            action.actionPerformed(actionEvent)
        }
    },
    GutterIconRenderer.Alignment.RIGHT
) {
    
    companion object {
        /**
         * 创建AnActionEvent
         */
        private fun createActionEvent(identifier: PsiIdentifier, project: com.intellij.openapi.project.Project): com.intellij.openapi.actionSystem.AnActionEvent {
            // 获取当前编辑器
            val fileEditorManager = com.intellij.openapi.fileEditor.FileEditorManager.getInstance(project)
            val editor = fileEditorManager.selectedTextEditor
            
            val dataContext = com.intellij.openapi.actionSystem.DataContext { dataId ->
                when (dataId) {
                    com.intellij.openapi.actionSystem.CommonDataKeys.PROJECT.name -> project
                    com.intellij.openapi.actionSystem.CommonDataKeys.PSI_ELEMENT.name -> identifier
                    com.intellij.openapi.actionSystem.CommonDataKeys.EDITOR.name -> editor
                    com.intellij.openapi.actionSystem.CommonDataKeys.PSI_FILE.name -> identifier.containingFile
                    else -> null
                }
            }
            
            val presentation = com.intellij.openapi.actionSystem.Presentation()
            val actionManager = com.intellij.openapi.actionSystem.ActionManager.getInstance()
            
            return com.intellij.openapi.actionSystem.AnActionEvent(
                null, // InputEvent
                dataContext,
                "EventJumpLineMarker",
                presentation,
                actionManager,
                0
            )
        }
        
        /**
         * 检查是否为ApplicationEvent的子类（递归）
         */
        private fun isApplicationEventRecursive(psiClass: PsiClass): Boolean {
            val superClass = psiClass.superClass ?: return false
            return superClass.name == "ApplicationEvent" || isApplicationEventRecursive(superClass)
        }
        
        /**
         * 搜索事件处理器方法（内联）
         */
        private fun findEventHandlersInline(project: com.intellij.openapi.project.Project, eventClass: PsiClass): List<PsiElement> {
            val handlers = mutableListOf<PsiElement>()
            
            try {
                ReferencesSearch.search(eventClass, GlobalSearchScope.projectScope(project))
                    .forEach { reference ->
                        val method = PsiTreeUtil.getParentOfType(reference.element, PsiMethod::class.java)
                        
                        if (method != null && 
                            method.parameterList.parameters.any { parameter ->
                                val type = parameter.type
                                type is PsiClassType && type.resolve() == eventClass
                            } && 
                            method.hasAnnotation("org.springframework.context.event.EventListener")) {
                            handlers.add(method)
                        }
                    }
            } catch (e: Exception) {
                // 静默处理异常
            }
            
            return handlers
        }
        
        /**
         * 导航到指定元素（内联）
         */
        private fun navigateToElementInline(element: PsiElement, project: com.intellij.openapi.project.Project) {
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
    
    /**
     * 检查是否为ApplicationEvent的子类
     */
    private fun isApplicationEvent(psiClass: PsiClass): Boolean {
        val superClass = psiClass.superClass ?: return false
        return superClass.name == "ApplicationEvent" || isApplicationEvent(superClass)
    }
    
    /**
     * 搜索事件处理器方法
     */
    private fun findEventHandlers(project: com.intellij.openapi.project.Project, eventClass: PsiClass): List<PsiElement> {
        val handlers = mutableListOf<PsiElement>()
        
        try {
            ReferencesSearch.search(eventClass, GlobalSearchScope.projectScope(project))
                .forEach { reference ->
                    val method = PsiTreeUtil.getParentOfType(reference.element, PsiMethod::class.java)
                    
                    if (method != null && 
                        hasEventClassAsParameter(method, eventClass) && 
                        isEventListenerMethod(method)) {
                        handlers.add(method)
                    }
                }
        } catch (e: Exception) {
            // 静默处理异常
        }
        
        return handlers
    }
    
    /**
     * 检查方法参数是否包含指定的事件类
     */
    private fun hasEventClassAsParameter(method: PsiMethod, eventClass: PsiClass): Boolean {
        return method.parameterList.parameters.any { parameter ->
            val type = parameter.type
            type is PsiClassType && type.resolve() == eventClass
        }
    }
    
    /**
     * 检查是否为事件监听器方法
     */
    private fun isEventListenerMethod(method: PsiMethod): Boolean {
        return method.hasAnnotation("org.springframework.context.event.EventListener")
    }
    
    /**
     * 导航到指定元素
     */
    private fun navigateToElement(element: PsiElement, project: com.intellij.openapi.project.Project) {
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
