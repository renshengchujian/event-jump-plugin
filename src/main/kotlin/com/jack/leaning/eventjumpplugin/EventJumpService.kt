package com.jack.leaning.eventjumpplugin

import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.psi.*
import com.intellij.psi.search.searches.ReferencesSearch
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.util.PsiTreeUtil
import com.intellij.openapi.editor.Editor
import com.intellij.openapi.fileEditor.FileEditorManager
import com.intellij.openapi.fileEditor.OpenFileDescriptor
import com.intellij.openapi.ui.Messages

/**
 * Event Jump Service - 提供事件跳转的核心服务
 */
@Service(Service.Level.PROJECT)
class EventJumpService {
    
    /**
     * 执行事件跳转
     */
    fun performEventJump(project: Project, editor: Editor, psiFile: PsiFile): Boolean {
        val currentElement = getCurrentElement(editor, psiFile) ?: return false
        
        return when {
            isEventMethod(currentElement) -> jumpToEventDefinition(currentElement, project, editor)
            isEventField(currentElement) -> jumpToEventUsage(currentElement, project, editor)
            isEventClass(currentElement) -> jumpToEventMethods(currentElement, project, editor)
            else -> false
        }
    }
    
    /**
     * 获取当前光标位置的PSI元素
     */
    private fun getCurrentElement(editor: Editor, psiFile: PsiFile): PsiElement? {
        val offset = editor.caretModel.offset
        return psiFile.findElementAt(offset)
    }
    
    /**
     * 判断是否为事件方法
     */
    private fun isEventMethod(element: PsiElement): Boolean {
        val method = PsiTreeUtil.getParentOfType(element, PsiMethod::class.java) ?: return false
        val name = method.name ?: return false
        return name.startsWith("on") || 
               name.contains("Event") || 
               name.contains("Listener") ||
               name.contains("Handler")
    }
    
    /**
     * 判断是否为事件字段
     */
    private fun isEventField(element: PsiElement): Boolean {
        val field = PsiTreeUtil.getParentOfType(element, PsiField::class.java) ?: return false
        val name = field.name ?: return false
        return name.contains("Event") || 
               name.contains("Listener") ||
               name.contains("Handler")
    }
    
    /**
     * 判断是否为事件类
     */
    private fun isEventClass(element: PsiElement): Boolean {
        val clazz = PsiTreeUtil.getParentOfType(element, PsiClass::class.java) ?: return false
        val name = clazz.name ?: return false
        return name.contains("Event") || 
               name.contains("Listener") ||
               name.contains("Handler")
    }
    
    /**
     * 跳转到事件定义
     */
    private fun jumpToEventDefinition(element: PsiElement, project: Project, editor: Editor): Boolean {
        val method = PsiTreeUtil.getParentOfType(element, PsiMethod::class.java) ?: return false
        
        // 查找方法引用
        val references = ReferencesSearch.search(method, GlobalSearchScope.projectScope(project))
        val firstRef = references.firstOrNull()
        
        return if (firstRef != null) {
            navigateToElement(firstRef.element, project, editor)
            true
        } else {
            Messages.showInfoMessage(project, "未找到事件定义", "Event Jump")
            false
        }
    }
    
    /**
     * 跳转到事件使用
     */
    private fun jumpToEventUsage(element: PsiElement, project: Project, editor: Editor): Boolean {
        val field = PsiTreeUtil.getParentOfType(element, PsiField::class.java) ?: return false
        
        // 查找字段使用
        val references = ReferencesSearch.search(field, GlobalSearchScope.projectScope(project))
        val firstRef = references.firstOrNull()
        
        return if (firstRef != null) {
            navigateToElement(firstRef.element, project, editor)
            true
        } else {
            Messages.showInfoMessage(project, "未找到事件使用", "Event Jump")
            false
        }
    }
    
    /**
     * 跳转到事件方法
     */
    private fun jumpToEventMethods(element: PsiElement, project: Project, editor: Editor): Boolean {
        val clazz = PsiTreeUtil.getParentOfType(element, PsiClass::class.java) ?: return false
        
        // 查找类中的事件方法
        val methods = clazz.methods.filter { 
            it.name.startsWith("on") || 
            it.name.contains("Event") || 
            it.name.contains("Listener") ||
            it.name.contains("Handler")
        }
        
        return if (methods.isNotEmpty()) {
            navigateToElement(methods.first(), project, editor)
            true
        } else {
            Messages.showInfoMessage(project, "未找到事件方法", "Event Jump")
            false
        }
    }
    
    /**
     * 导航到指定元素
     */
    private fun navigateToElement(element: PsiElement, project: Project, editor: Editor): Boolean {
        val file = element.containingFile
        val virtualFile = file.virtualFile
        
        return if (virtualFile != null) {
            val fileEditorManager = FileEditorManager.getInstance(project)
            val openFileDescriptor = OpenFileDescriptor(project, virtualFile, element.textRange.startOffset)
            fileEditorManager.openTextEditor(openFileDescriptor, true)
            true
        } else {
            false
        }
    }
    
    /**
     * 获取事件相关的所有元素
     */
    fun getEventRelatedElements(project: Project, psiFile: PsiFile): List<PsiElement> {
        val elements = mutableListOf<PsiElement>()
        
        // 查找所有事件方法
        PsiTreeUtil.processElements(psiFile) { element ->
            if (isEventMethod(element) || isEventField(element) || isEventClass(element)) {
                elements.add(element)
            }
            true
        }
        
        return elements
    }
}