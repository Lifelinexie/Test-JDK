package com.xwl.demo1.controller;

/**
 * @ProjectName: Test-JDK
 * @Package: com.xwl.demo1.controller
 * @ClassName: StructuredTestController
 * @Author: 23136
 * @Description:
 * @Date: 2026/1/29 23:45
 * @Version: 1.0
 * @Modified By:
 */
import com.xwl.demo1.aop.TraceContext;
import com.xwl.demo1.aop.Traceable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.concurrent.StructuredTaskScope;
import java.util.concurrent.ExecutionException;

@RestController
public class StructuredTestController {

	private static final Logger logger = LoggerFactory.getLogger(StructuredTestController.class);

	/**
	 * 使用结构化并发重新实现 testChainThreads 方法
	 * 场景：线程A -> 线程B -> 线程C（链式调用）
	 */
	@Traceable(level = Traceable.TraceLevel.INFO, operation = "结构化并发-链式调用测试")
	@GetMapping("/structured/test1")
	public String structuredTestChainThreads() {
		String mainThreadTraceId = TraceContext.getCurrentTraceId();
		logger.info("🏁 主线程开始 - TraceID: {}", mainThreadTraceId);

		// 使用结构化并发管理所有子任务
		try (var scope = StructuredTaskScope.<String>open()) {

			// 提交线程A任务
			StructuredTaskScope.Subtask<String> threadA = scope.fork(() -> {
				String traceIdA = TraceContext.getCurrentTraceId();
				logger.info("🧵 线程A执行 - TraceID: {}", traceIdA);

				simulateBusinessLogic("线程A");
				return "线程A完成";
			});

			// 等待线程A完成后，再启动线程B
			scope.join();

			if (threadA.state() == StructuredTaskScope.Subtask.State.SUCCESS) {
				// 启动线程B
				try (var scopeB = StructuredTaskScope.<String>open()) {
					StructuredTaskScope.Subtask<String> threadB = scopeB.fork(() -> {
						String traceIdB = TraceContext.getCurrentTraceId();
						logger.info("  ↳ 🧵 线程B执行 - TraceID: {}", traceIdB);

						simulateBusinessLogic("线程B");
						return "线程B完成";
					});

					scopeB.join();

					if (threadB.state() == StructuredTaskScope.Subtask.State.SUCCESS) {
						// 启动线程C
						try (var scopeC = StructuredTaskScope.<String>open()) {
							StructuredTaskScope.Subtask<String> threadC = scopeC.fork(() -> {
								String traceIdC = TraceContext.getCurrentTraceId();
								logger.info("    ↳ 🧵 线程C执行 - TraceID: {}", traceIdC);
								simulateBusinessLogic("线程C");
								return "线程C完成";
							});

							scopeC.join();

							if (threadC.state() == StructuredTaskScope.Subtask.State.SUCCESS) {
								logger.info("✅ 链式调用测试完成 - TraceID: {}", mainThreadTraceId);
								return "结构化并发链式调用测试完成，TraceID: " + mainThreadTraceId;
							} else {
								throw new RuntimeException("线程C执行失败: " + threadC.exception().getMessage());
							}
						}
					} else {
						throw new RuntimeException("线程B执行失败: " + threadB.exception().getMessage());
					}
				}
			} else {
				throw new RuntimeException("线程A执行失败: " + threadA.exception().getMessage());
			}

		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new RuntimeException("任务被中断", e);
		} catch (Exception e) {
			throw new RuntimeException("执行失败", e);
		}

	}



	/**
	 * 使用结构化并发重新实现 testParallelThreads 方法
	 * 场景：线程A同时调用线程B和线程C（并行调用）
	 */
	@Traceable(level = Traceable.TraceLevel.INFO, operation = "结构化并发-并行调用测试")
	@GetMapping("/structured/test2")
	public String structuredTestParallelThreads() {
//		String mainThreadTraceId = TraceContext.getCurrentTraceId();
//		logger.info("🏁 主线程开始并行测试 - TraceID: {}", mainThreadTraceId);
//
//		// 使用 ShutdownOnFailure 策略：任一任务失败则取消其他任务
//		try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
//
//			// 并行提交线程B和线程C
//			StructuredTaskScope.Subtask<String> threadB = scope.fork(() -> {
//				String traceIdB = TraceContext.getCurrentTraceId();
//				logger.info("🧵 线程B执行（并行） - TraceID: {}", traceIdB);
//				simulateBusinessLogic("并行线程B");
//				return "线程B完成";
//			});
//
//			StructuredTaskScope.Subtask<String> threadC = scope.fork(() -> {
//				String traceIdC = TraceContext.getCurrentTraceId();
//				logger.info("🧵 线程C执行（并行） - TraceID: {}", traceIdC);
//				simulateBusinessLogic("并行线程C");
//				return "线程C完成";
//			});
//
//			// 等待所有任务完成或第一个任务失败
//			scope.join();
//			// 如果有任务失败，这里会抛出异常
//			scope.throwIfFailed();
//
//			logger.info("✅ 并行调用测试完成 - TraceID: {}", mainThreadTraceId);
//			return "结构化并发并行调用测试完成，TraceID: " + mainThreadTraceId;
//
//		} catch (InterruptedException e) {
//			Thread.currentThread().interrupt();
//			throw new RuntimeException("任务被中断", e);
//		} catch (ExecutionException e) {
//			throw new RuntimeException("任务执行失败", e);
//		}
		return "0";
	}

	/**
	 * 使用 ShutdownOnSuccess 策略的示例
	 * 场景：多个任务竞速，返回第一个成功的结果
	 */
	@Traceable(level = Traceable.TraceLevel.INFO, operation = "结构化并发-竞速调用测试")
	@GetMapping("/structured/test-race")
	public String structuredTestRaceCondition() {
//		String mainThreadTraceId = TraceContext.getCurrentTraceId();
//		logger.info("🏁 开始竞速测试 - TraceID: {}", mainThreadTraceId);
//
//		// 使用 ShutdownOnSuccess 策略：第一个任务成功就返回
//		try (var scope = new StructuredTaskScope.ShutdownOnSuccess<String>()) {
//
//			// 提交多个可能产生结果的任务
//			scope.fork(() -> {
//				Thread.sleep(200); // 模拟较慢的任务
//				return "数据源A的结果";
//			});
//
//			scope.fork(() -> {
//				Thread.sleep(100); // 模拟较快的任务
//				return "数据源B的结果";
//			});
//
//			scope.fork(() -> {
//				Thread.sleep(150); // 模拟中等速度的任务
//				return "数据源C的结果";
//			});
//
//			// 等待第一个任务成功
//			scope.join();
//
//			// 获取第一个成功的结果
//			String result = scope.result();
//			logger.info("✅ 竞速测试完成 - TraceID: {}, 结果: {}", mainThreadTraceId, result);
//			return "结构化并发竞速测试完成，结果: " + result;
//
//		} catch (InterruptedException e) {
//			Thread.currentThread().interrupt();
//			throw new RuntimeException("任务被中断", e);
//		} catch (Exception e) {
//			throw new RuntimeException("所有任务都失败了", e);
//		}
		return "0";
	}

	/**
	 * 模拟业务逻辑
	 */
	private void simulateBusinessLogic(String threadName) {
		try {
			Thread.sleep(100);
			logger.info("    📊 {} 执行业务逻辑 - TraceID: {}", threadName,
				TraceContext.getCurrentTraceId());
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new RuntimeException("业务逻辑执行中断", e);
		}
	}
}
