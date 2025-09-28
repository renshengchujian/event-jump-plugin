package com.jack.leaning.eventjumpplugin

import com.intellij.codeInsight.daemon.LineMarkerInfo
import com.intellij.codeInsight.daemon.LineMarkerProvider
import com.intellij.openapi.editor.markup.GutterIconRenderer
import com.intellij.psi.*
import com.intellij.psi.search.GlobalSearchScope
import com.intellij.psi.search.searches.ReferencesSearch
import com.intellij.psi.util.PsiTreeUtil

/**
 * 事件跳转行标记提供器
 * 在事件类前面添加图标，点击图标实现跳转
 */
class EventJumpLineMarkerProvider : LineMarkerProvider {
    
    companion object {
        private const val EVENT_LISTENER_ANNOTATION = "org.springframework.context.event.EventListener"
    }
    
    override fun getLineMarkerInfo(element: PsiElement): LineMarkerInfo<*>? {
        // 只处理变量标识符
        if (element !is PsiIdentifier) {
            return null
        }
        
        val identifier = element
        val parent = identifier.parent
        
        // 优先处理类名（new表达式中的类名）
        if (parent is PsiNewExpression) {
            val newExpression = parent
            val type = newExpression.type
            
            // 检查是否为ApplicationEvent的子类
            if (isApplicationEventSubclass(type)) {
                return createEventLineMarker(identifier, null)
            }
        }
        
        // 处理Java代码引用元素（PsiJavaCodeReferenceElement）
        if (parent is PsiJavaCodeReferenceElement) {
            val referenceElement = parent
            val grandParent = referenceElement.parent
            
            // 如果父元素是new表达式，检查类型
            if (grandParent is PsiNewExpression) {
                val newExpression = grandParent
                val type = newExpression.type
                
                // 检查是否为ApplicationEvent的子类
                if (isApplicationEventSubclass(type)) {
                    return createEventLineMarker(identifier, null)
                }
            }
        }
        
        // 最后处理变量声明（只有在没有类名的情况下）
        if (parent is PsiVariable) {
            val variable = parent
            val type = variable.type
            
            // 检查是否为ApplicationEvent的子类
            if (isApplicationEventSubclass(type)) {
                // 检查同一行是否有new表达式
                if (!hasNewExpressionOnSameLine(variable)) {
                    return createEventLineMarker(identifier, variable)
                }
            }
        }
        
        return null
    }
    
    /**
     * 检查类型是否为ApplicationEvent的子类
     */
    private fun isApplicationEventSubclass(type: PsiType?): Boolean {
        if (type !is PsiClassType) {
            return false
        }
        
        val psiClass = type.resolve()
        return psiClass != null && isApplicationEvent(psiClass)
    }
    
    /**
     * 检查同一行是否有变量声明
     */
    private fun hasVariableDeclarationOnSameLine(newExpression: PsiNewExpression): Boolean {
        val parent = newExpression.parent
        
        // 检查父元素是否是变量声明
        if (parent is PsiVariable) {
            return true
        }
        
        // 检查父元素的父元素是否是变量声明（处理更复杂的情况）
        val grandParent = parent?.parent
        if (grandParent is PsiVariable) {
            return true
        }
        
        return false
    }
    
    /**
     * 检查同一行是否有new表达式
     */
    private fun hasNewExpressionOnSameLine(variable: PsiVariable): Boolean {
        val parent = variable.parent
        
        // 检查父元素是否是变量声明语句
        if (parent is PsiDeclarationStatement) {
            // 检查变量声明语句中是否有new表达式
            val initializer = variable.initializer
            if (initializer is PsiNewExpression) {
                return true
            }
        }
        
        return false
    }
    
    /**
     * 检查是否为ApplicationEvent的子类
     */
    private fun isApplicationEvent(psiClass: PsiClass): Boolean {
        val superClass = psiClass.superClass ?: return false
        return superClass.name == "ApplicationEvent" || isApplicationEvent(superClass)
    }
    
    /**
     * 创建事件行标记
     */
    private fun createEventLineMarker(identifier: PsiIdentifier, variable: PsiVariable?): LineMarkerInfo<*>? {
        // 直接创建行标记，点击时再处理跳转
        return EventJumpLineMarkerInfo(identifier)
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
        return method.hasAnnotation(EVENT_LISTENER_ANNOTATION)
    }
}
