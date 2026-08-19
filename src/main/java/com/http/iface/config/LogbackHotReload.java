package com.http.iface.config;

import java.io.File;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.joran.JoranConfigurator;
import jakarta.annotation.PostConstruct;

/**
 * Spring Boot 4 / Logback 1.5 经 logging.config 加载时，XML 的 scan 可能不生效。
 * 监视 conf/logback.xml，变更后重新加载，效果对齐 fsgateway 热加载。
 */
@Component
@ConditionalOnProperty(name = "logging.config")
public class LogbackHotReload implements DisposableBean {

	private static final Logger log = LoggerFactory.getLogger(LogbackHotReload.class);

	@Value("${logging.config}")
	private String loggingConfig;

	private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
		Thread t = new Thread(r, "logback-hot-reload");
		t.setDaemon(true);
		return t;
	});

	private File configFile;
	private long lastModified;

	@PostConstruct
	void start() {
		configFile = resolveFile(loggingConfig);
		if (configFile == null || !configFile.isFile()) {
			log.warn("logback 配置文件不存在，跳过热加载: {}", loggingConfig);
			return;
		}
		lastModified = configFile.lastModified();
		log.info("logback 热加载已启用，监视 {}（约 10 秒检测一次，无需重启）", configFile.getAbsolutePath());
		scheduler.scheduleWithFixedDelay(this::reloadIfChanged, 10, 10, TimeUnit.SECONDS);
	}

	private void reloadIfChanged() {
		try {
			if (configFile == null || !configFile.isFile()) {
				return;
			}
			long modified = configFile.lastModified();
			if (modified <= lastModified) {
				return;
			}
			lastModified = modified;
			LoggerContext context = (LoggerContext) LoggerFactory.getILoggerFactory();
			JoranConfigurator configurator = new JoranConfigurator();
			configurator.setContext(context);
			context.reset();
			configurator.doConfigure(configFile);
			log.info("已热加载 logback 配置: {}", configFile.getAbsolutePath());
		} catch (Exception e) {
			System.err.println("logback 热加载失败: " + e.getMessage());
		}
	}

	private static File resolveFile(String location) {
		if (location == null || location.isBlank()) {
			return null;
		}
		String path = location.trim();
		if (path.startsWith("file:")) {
			path = path.substring("file:".length());
			if (path.startsWith("//")) {
				path = path.substring(2);
			}
		}
		return new File(path);
	}

	@Override
	public void destroy() {
		scheduler.shutdownNow();
	}
}
