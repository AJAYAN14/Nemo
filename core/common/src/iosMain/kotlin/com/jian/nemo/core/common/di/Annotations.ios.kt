package com.jian.nemo.core.common.di

@Target(AnnotationTarget.CONSTRUCTOR, AnnotationTarget.FIELD, AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
actual annotation class Inject()

@Retention(AnnotationRetention.RUNTIME)
actual annotation class Singleton()

@Target(AnnotationTarget.ANNOTATION_CLASS)
@Retention(AnnotationRetention.RUNTIME)
actual annotation class Qualifier()
