package com.xwl.demo1.aop;

/**
 * @ProjectName: Test-JDK
 * @Package: com.xwl.demo1
 * @ClassName: Traceable
 * @Author: 23136
 * @Description:
 * @Date: 2026/1/29 23:22
 * @Version: 1.0
 * @Modified By:
 */
import java.lang.annotation.*;

/**
 * 请求跟踪注解
 * 被此注解标记的方法将启用请求跟踪功能
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Traceable {

	/**
	 * 跟踪级别
	 */
	TraceLevel level() default TraceLevel.INFO;

	/**
	 * 是否记录参数
	 */
	boolean logParams() default true;

	/**
	 * 是否记录返回值
	 */
	boolean logResult() default true;

	/**
	 * 是否记录执行时间
	 */
	boolean logExecutionTime() default true;

	/**
	 * 自定义操作描述
	 */
	String operation() default "";

	/**
	 * 跟踪级别枚举
	 */
	enum TraceLevel {
		DEBUG, INFO, WARN, ERROR
	}
}
