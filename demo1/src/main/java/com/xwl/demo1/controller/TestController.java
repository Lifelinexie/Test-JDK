package com.xwl.demo1.controller;

/**
 * @ProjectName: Test-JDK
 * @Package: com.xwl.demo1.controller
 * @ClassName: TestController
 * @Author: 23136
 * @Description:
 * @Date: 2026/1/29 23:24
 * @Version: 1.0
 * @Modified By:
 */
import com.xwl.demo1.aop.TraceContext;
import com.xwl.demo1.aop.Traceable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * 测试Scoped Values在多线程环境中的传递
 * 演示Traceable注解与Scoped Values的结合使用
 */
@RestController
public class TestController {

	private static final Logger logger = LoggerFactory.getLogger(TestController.class);

	// 创建虚拟线程执行器（JDK 21+）
	private final ExecutorService virtualThreadExecutor = Executors.newVirtualThreadPerTaskExecutor();

	/**
	 * 测试场景1：线程A -> 线程B -> 线程C（链式调用）
	 * 各线程依次创建，演示Scoped Values的继承
	 */
	@Traceable(level = Traceable.TraceLevel.INFO, operation = "链式线程调用测试")
	@GetMapping("/test1")
	public String testChainThreads() {
		String mainThreadTraceId = TraceContext.getCurrentTraceId();
		logger.info("🏁 主线程开始 - TraceID: {}", mainThreadTraceId);
		ScopedValue.where(TraceContext.TRACE_ID, TraceContext.getCurrentTraceId())
						 .run(() -> ThreadA());
		logger.info("✅ 链式调用测试完成 - TraceID: {}", mainThreadTraceId);
		return "链式线程调用测试完成，TraceID: " + mainThreadTraceId;
	}

	@Traceable(level = Traceable.TraceLevel.INFO, operation = "链式线程调用测试")
	public void ThreadA() {
//		String ThreadA = TraceContext.getCurrentTraceId();
//		logger.info("ThreadA开始 - TraceID: {}", ThreadA);
	}

	private void ThreadB() {
		String ThreadB = TraceContext.getCurrentTraceId();
		logger.info("ThreadB开始 - TraceID: {}", ThreadB);
	}

	/**
	 * 测试场景2：线程A同时调用线程B和线程C（并行调用）
	 * 演示同一作用域下多个子线程的Scoped Values继承
	 */
	@Traceable(level = Traceable.TraceLevel.INFO, operation = "并行线程调用测试")
	@GetMapping("/test2")
	public String testParallelThreads() {
		String mainThreadTraceId = TraceContext.getCurrentTraceId();
		logger.info("🏁 主线程开始并行测试 - TraceID: {}", mainThreadTraceId);

		// 线程B和线程C并行执行
		CompletableFuture<Void> threadB = CompletableFuture.runAsync(() -> {
			String traceIdB = TraceContext.getCurrentTraceId();
			logger.info("🧵 线程B执行（并行） - TraceID: {}", traceIdB);
			simulateBusinessLogic("并行线程B");
		}, virtualThreadExecutor);

		CompletableFuture<Void> threadC = CompletableFuture.runAsync(() -> {
			String traceIdC = TraceContext.getCurrentTraceId();
			logger.info("🧵 线程C执行（并行） - TraceID: {}", traceIdC);
			simulateBusinessLogic("并行线程C");
		}, virtualThreadExecutor);

		// 等待所有并行任务完成
		CompletableFuture.allOf(threadB, threadC).join();
		logger.info("✅ 并行调用测试完成 - TraceID: {}", mainThreadTraceId);

		return "并行线程调用测试完成，TraceID: " + mainThreadTraceId;
	}

	/**
	 * 测试场景3：混合虚拟线程和平台线程
	 * 演示Scoped Values在不同线程类型中的表现
	 */
	@Traceable(level = Traceable.TraceLevel.DEBUG, operation = "混合线程类型测试")
	@GetMapping("/test3")
	public String testMixedThreadTypes() {
		String mainTraceId = TraceContext.getCurrentTraceId();
		logger.info("🔀 开始混合线程类型测试 - TraceID: {}", mainTraceId);

		// 虚拟线程
		CompletableFuture<Void> virtualThread = CompletableFuture.runAsync(() -> {
			logger.info("🌱 虚拟线程执行 - TraceID: {}", TraceContext.getCurrentTraceId());
		}, virtualThreadExecutor);

		// 平台线程（传统线程池）
		CompletableFuture<Void> platformThread = CompletableFuture.runAsync(() -> {
			logger.info("⚙️ 平台线程执行 - TraceID: {}", TraceContext.getCurrentTraceId());
		});

		CompletableFuture.allOf(virtualThread, platformThread).join();
		logger.info("✅ 混合线程测试完成 - TraceID: {}", mainTraceId);

		return "混合线程类型测试完成";
	}

	/**
	 * 模拟业务逻辑，包含I/O操作
	 */
	private void simulateBusinessLogic(String threadName) {
		try {
			// 模拟I/O操作（虚拟线程在此处会被挂起）
			Thread.sleep(100);
			logger.info("    📊 {} 执行业务逻辑 - TraceID: {}", threadName, TraceContext.getCurrentTraceId());

			// 模拟数据库查询
			Thread.sleep(50);

		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			logger.error("❌ 业务逻辑执行中断", e);
		}
	}

	/**
	 * 测试Scoped Values的嵌套作用域
	 */
	@Traceable(level = Traceable.TraceLevel.INFO, operation = "嵌套作用域测试")
	@GetMapping("/test-nested")
	public String testNestedScopes() {
		String outerTraceId = TraceContext.getCurrentTraceId();
		logger.info("🎯 外层作用域 - TraceID: {}", outerTraceId);

		// 内层作用域
		ScopedValue.where(TraceContext.CUSTOM_ATTRIBUTES, new java.util.HashMap<>())
			.run(() -> {
				String innerTraceId = TraceContext.getCurrentTraceId();
				logger.info("  ↪️ 内层作用域 - TraceID: {}", innerTraceId);

				// 验证内外层TraceID相同
				if (outerTraceId.equals(innerTraceId)) {
					logger.info("  ✅ TraceID在作用域间正确传递");
				}

				// 在内层作用域中创建线程
				CompletableFuture.runAsync(() -> {
					logger.info("    🧵 内层作用域中的线程 - TraceID: {}", TraceContext.getCurrentTraceId());
				}, virtualThreadExecutor);
			});

		logger.info("🎯 回到外层作用域 - TraceID: {}", outerTraceId);
		return "嵌套作用域测试完成";
	}
}
