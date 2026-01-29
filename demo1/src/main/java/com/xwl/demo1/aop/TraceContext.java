package com.xwl.demo1.aop;

/**
 * @ProjectName: Test-JDK
 * @Package: com.xwl.demo1
 * @ClassName: TraceContext
 * @Author: 23136
 * @Description:
 * @Date: 2026/1/29 23:22
 * @Version: 1.0
 * @Modified By:
 */
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 请求跟踪上下文管理类
 * 使用 Scoped Values 替代 ThreadLocal，避免内存泄漏
 */
public class TraceContext {

	// 定义 Scoped Values 用于存储跟踪信息
	public static final ScopedValue<String> TRACE_ID = ScopedValue.newInstance();
	public static final ScopedValue<String> SPAN_ID = ScopedValue.newInstance();
	public static final ScopedValue<Long> START_TIME = ScopedValue.newInstance();
	public static final ScopedValue<Map<String, Object>> CUSTOM_ATTRIBUTES = ScopedValue.newInstance();

	/**
	 * 生成唯一的跟踪ID
	 */
	public static String generateTraceId() {
		return "TRACE-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
	}

	/**
	 * 生成Span ID
	 */
	public static String generateSpanId() {
		return "SPAN-" + UUID.randomUUID().toString().replace("-", "").substring(0, 8);
	}

	/**
	 * 获取当前跟踪ID（在Scoped Values作用域内使用）
	 */
	public static String getCurrentTraceId() {
		return TRACE_ID.orElse("NO-SPAN");
	}

	/**
	 * 获取当前Span ID
	 */
	public static String getCurrentSpanId() {
		return SPAN_ID.orElse("NO-SPAN");
	}

	/**
	 * 添加自定义属性
	 */
	public static void addAttribute(String key, Object value) {
		Map<String, Object> attributes = CUSTOM_ATTRIBUTES.orElse(new HashMap<>());
		attributes.put(key, value);
	}
}
