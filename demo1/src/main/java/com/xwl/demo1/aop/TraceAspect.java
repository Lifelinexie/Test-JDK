package com.xwl.demo1.aop;

/**
 * @ProjectName: Test-JDK
 * @Package: com.xwl.demo1
 * @ClassName: TraceAspect
 * @Author: 23136
 * @Description:
 * @Date: 2026/1/29 23:23
 * @Version: 1.0
 * @Modified By:
 */
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.servlet.http.HttpServletRequest;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * 基于 Scoped Values 的请求跟踪切面
 * 结合 AOP 和 Scoped Values 实现安全、高效的请求跟踪
 */
@Aspect
@Component
public class TraceAspect {

	private static final Logger logger = LoggerFactory.getLogger(TraceAspect.class);

	/**
	 * 切点定义：拦截所有被 @Traceable 注解标记的方法
	 */
	@Pointcut("@annotation(com.xwl.demo1.aop.Traceable)")
	public void tracePointcut() {}

	/**
	 * 切点定义：拦截Controller层所有方法
	 */
	@Pointcut("execution(* com.xwl.demo1.controller..*(..))")
	public void controllerPointcut() {}

	/**
	 * 环绕通知：处理请求跟踪逻辑
	 */
	@Around("tracePointcut() || controllerPointcut()")
	public Object traceMethod(ProceedingJoinPoint joinPoint) throws Throwable {
		MethodSignature signature = (MethodSignature) joinPoint.getSignature();
		Method method = signature.getMethod();

		// 获取注解配置（如果方法上有 @Traceable 注解）
		Traceable traceable = method.getAnnotation(Traceable.class);
		Traceable.TraceLevel level = traceable != null ? traceable.level() : Traceable.TraceLevel.INFO;
		boolean logParams = traceable == null || traceable.logParams();
		boolean logResult = traceable == null || traceable.logResult();
		boolean logExecutionTime = traceable == null || traceable.logExecutionTime();
		String operation = traceable != null && !traceable.operation().isEmpty() ?
			traceable.operation() : method.getName();

		// 使用 Scoped Values 绑定跟踪上下文
		return ScopedValue.where(TraceContext.TRACE_ID,
				"NO-SPAN".equals(TraceContext.getCurrentTraceId()) ? TraceContext.generateTraceId() : TraceContext.getCurrentTraceId())
			.where(TraceContext.SPAN_ID, TraceContext.generateSpanId())
			.where(TraceContext.START_TIME, System.currentTimeMillis())
			.where(TraceContext.CUSTOM_ATTRIBUTES, new HashMap<>())
			.call(() -> executeWithTracing(joinPoint, method, level, logParams,
				logResult, logExecutionTime, operation));
	}

	/**
	 * 在 Scoped Values 上下文中执行方法并记录跟踪信息
	 */
	private Object executeWithTracing(ProceedingJoinPoint joinPoint, Method method,
									  Traceable.TraceLevel level, boolean logParams,
									  boolean logResult, boolean logExecutionTime,
									  String operation) throws Throwable {

		String traceId = TraceContext.TRACE_ID.get();
		String spanId = TraceContext.SPAN_ID.get();
		long startTime = TraceContext.START_TIME.get();

		// 记录方法开始信息
		logWithLevel(level, "🚀 开始执行: {}.{}, TraceID: {}, SpanID: {}",
			method.getDeclaringClass().getSimpleName(), operation, traceId, spanId);

		// 记录请求参数（如果启用）
		if (logParams) {
			Map<String, Object> params = getMethodParameters(joinPoint);
			TraceContext.addAttribute("methodParams", params);
			logWithLevel(level, "📝 方法参数 - TraceID: {}, 参数: {}", traceId, params);
		}

		// 记录HTTP请求信息（如果是Controller方法）
		logHttpRequestInfo(traceId, spanId, level);

		try {
			// 执行目标方法
			Object result = joinPoint.proceed();
			long endTime = System.currentTimeMillis();

			// 记录返回结果（如果启用）
			if (logResult) {
				TraceContext.addAttribute("methodResult", result);
				logWithLevel(level, "✅ 方法返回 - TraceID: {}, 结果: {}", traceId,
					result != null ? result.toString() : "null");
			}

			// 记录执行时间（如果启用）
			if (logExecutionTime) {
				long executionTime = endTime - startTime;
				TraceContext.addAttribute("executionTime", executionTime);
				logWithLevel(level, "⏱️ 执行耗时 - TraceID: {}, 耗时: {}ms", traceId, executionTime);

				// 警告慢方法
				if (executionTime > 1000) {
					logWithLevel(Traceable.TraceLevel.WARN,
						"🐌 慢方法检测 - TraceID: {}, 方法: {}, 耗时: {}ms",
						traceId, operation, executionTime);
				}
			}

			return result;

		} catch (Throwable ex) {
			long endTime = System.currentTimeMillis();
			long executionTime = endTime - startTime;

			// 记录异常信息
			TraceContext.addAttribute("exception", ex.getMessage());
			TraceContext.addAttribute("executionTime", executionTime);

			logWithLevel(Traceable.TraceLevel.ERROR,
				"❌ 方法异常 - TraceID: {}, 方法: {}, 异常: {}, 耗时: {}ms",
				traceId, operation, ex.getMessage(), executionTime);

			throw ex;
		} finally {
			logWithLevel(level, "🏁 执行结束: {}.{}, TraceID: {}",
				method.getDeclaringClass().getSimpleName(), operation, traceId);
		}
	}

	/**
	 * 根据级别记录日志
	 */
	private void logWithLevel(Traceable.TraceLevel level, String format, Object... args) {
		switch (level) {
			case DEBUG:
				logger.debug(format, args);
				break;
			case INFO:
				logger.info(format, args);
				break;
			case WARN:
				logger.warn(format, args);
				break;
			case ERROR:
				logger.error(format, args);
				break;
			default:
				logger.info(format, args);
		}
	}

	/**
	 * 获取方法参数信息
	 */
	private Map<String, Object> getMethodParameters(ProceedingJoinPoint joinPoint) {
		Map<String, Object> params = new HashMap<>();
		MethodSignature signature = (MethodSignature) joinPoint.getSignature();
		String[] paramNames = signature.getParameterNames();
		Object[] paramValues = joinPoint.getArgs();

		for (int i = 0; i < paramNames.length; i++) {
			// 处理文件上传参数
			if (paramValues[i] instanceof org.springframework.web.multipart.MultipartFile) {
				org.springframework.web.multipart.MultipartFile file =
					(org.springframework.web.multipart.MultipartFile) paramValues[i];
				params.put(paramNames[i], "File: " + file.getOriginalFilename());
			} else {
				params.put(paramNames[i], paramValues[i]);
			}
		}

		return params;
	}

	/**
	 * 记录HTTP请求信息（针对Controller方法）
	 */
	private void logHttpRequestInfo(String traceId, String spanId, Traceable.TraceLevel level) {
		try {
			ServletRequestAttributes attributes =
				(ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
			if (attributes != null) {
				HttpServletRequest request = (HttpServletRequest) attributes.getRequest();

				Map<String, Object> httpInfo = new HashMap<>();
				httpInfo.put("ip", request.getRemoteAddr());
				httpInfo.put("url", request.getRequestURL().toString());
				httpInfo.put("method", request.getMethod());
				httpInfo.put("userAgent", request.getHeader("User-Agent"));

				TraceContext.addAttribute("httpRequest", httpInfo);

				logWithLevel(level, "🌐 HTTP请求 - TraceID: {}, IP: {}, URL: {}, Method: {}",
					traceId, request.getRemoteAddr(), request.getRequestURL(), request.getMethod());
			}
		} catch (Exception e) {
			// 忽略获取HTTP上下文时的异常（非Web环境）
		}
	}
}
