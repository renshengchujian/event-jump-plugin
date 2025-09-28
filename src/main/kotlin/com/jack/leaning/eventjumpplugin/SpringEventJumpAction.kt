package com.jack.leaning.eventjumpplugin

import com.intellij.openapi.actionSystem.*
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.editor.ScrollType
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.project.Project
import com.intellij.openapi.ui.Messages
import com.intellij.psi.*
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.search.searches.ReferencesSearch
import com.intellij.psi.util.PsiTreeUtil

/**
 * Spring事件跳转动作
 * 功能：从Spring事件类跳转到对应的事件处理器方法
 */
class SpringEventJumpAction : AnAction() {
    
    companion object {
        private const val EVENT_LISTENER_ANNOTATION = "org.springframework.context.event.EventListener"
    }
    
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val editor = e.getData(CommonDataKeys.EDITOR)
        
        // 获取当前选中的PSI元素
        val currentPsiElement = e.getData(LangDataKeys.PSI_ELEMENT) ?: return
        
        // 获取PsiClass
        val psiClass = getPsiClass(currentPsiElement) ?: return
        
        // 检查是否为ApplicationEvent的子类
        if (!isApplicationEvent(psiClass)) {
            return
        }
        
        // 搜索事件处理器
        val eventHandlers = findEventHandlers(project, psiClass)
        
        if (eventHandlers.isNotEmpty() && editor != null) {
            navigateToElement(eventHandlers.first(), project, editor)
        }
    }
    
    /**
     * 搜索事件处理器方法
     */
    private fun findEventHandlers(project: Project, eventClass: PsiClass): List<PsiElement> {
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
     * 获取PsiClass
     */
    private fun getPsiClass(element: PsiElement): PsiClass? {
        return when (element) {
            is PsiMethod -> element.containingClass
            is PsiClass -> element
            is PsiIdentifier -> {
                // 处理标识符，尝试通过类名查找
                val className = element.text
                val psiFacade = JavaPsiFacade.getInstance(element.project)
                
                // 尝试多种搜索范围
                var foundClass = psiFacade.findClass(className, GlobalSearchScope.projectScope(element.project))
                
                if (foundClass == null) {
                    // 尝试全局搜索范围
                    foundClass = psiFacade.findClass(className, GlobalSearchScope.allScope(element.project))
                }
                
                if (foundClass == null) {
                    // 尝试通过引用解析
                    val reference = element.reference
                    if (reference != null) {
                        val resolved = reference.resolve()
                        if (resolved is PsiClass) {
                            foundClass = resolved
                        }
                    }
                }
                
                if (foundClass == null) {
                    // 尝试查找父元素中的类引用
                    val parent = element.parent
                    if (parent is PsiJavaCodeReferenceElement) {
                        val resolved = parent.resolve()
                        if (resolved is PsiClass) {
                            foundClass = resolved
                        }
                    }
                }
                
                foundClass
            }
            is PsiVariable -> {
                // 处理变量，获取其类型
                val type = element.type
                if (type is PsiClassType) {
                    type.resolve()
                } else null
            }
            is PsiJavaToken -> {
                // 处理Java token
                val reference = element.reference
                val resolved = (reference?.resolve() as? PsiClass)
                if (resolved != null) {
                    resolved
                } else {
                    val psiFacade = JavaPsiFacade.getInstance(element.project)
                    psiFacade.findClass(element.text, GlobalSearchScope.projectScope(element.project))
                }
            }
            else -> null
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
     * 检查是否为事件监听器方法
     */
    private fun isEventListenerMethod(method: PsiMethod): Boolean {
        return method.hasAnnotation(EVENT_LISTENER_ANNOTATION)
    }
    
    
    /**
     * 导航到指定元素
     */
    private fun navigateToElement(element: PsiElement, project: Project, editor: Editor) {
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
                it.scrollingModel.scrollToCaret(ScrollType.CENTER)
                it.selectionModel.removeSelection()
            }
        } catch (e: Exception) {
            // 静默处理异常
        }
    }
    
    override fun getActionUpdateThread(): ActionUpdateThread {
        return ActionUpdateThread.BGT
    }
    
    override fun update(e: AnActionEvent) {
        val project = e.project
        val psiElement = e.getData(LangDataKeys.PSI_ELEMENT)
        
        e.presentation.isEnabledAndVisible = project != null && psiElement != null
    }
}
