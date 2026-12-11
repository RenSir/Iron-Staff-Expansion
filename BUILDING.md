# 构建

需要Java17、附带的Gradle8.8 wrapper、Forge1.20.1-47.4.20。

1. 把外部依赖 `irons_spellbooks-1.20.1-3.16.4.jar` 放入根目录 `libs/`。
2. Windows执行 `gradlew.bat build`，其他系统执行 `./gradlew build`。
3. 重混淆后的模组JAR位于 `build/libs/`；不要把 `-sources.jar` 当模组安装。

首次构建需要下载Gradle/Forge组件。依赖JAR不随源码分发。
脚本保留可选的父目录缓存位置；独立克隆使用 `libs/` 即可。

## 开发运行

在 `test-deps/` 放入以下原版依赖，文件名保持一致：

- `curios-5.14.1+1.20.1.jar`
- `geckolib-4.8.4.jar`
- `player-animation-lib-1.0.2-rc1+1.20.jar`
- `irons_lib-1.20.1-2.4.0.jar`

```text
gradlew.bat runClient -PruntimeModsDir=test-deps
gradlew.bat runGameTestServer -PruntimeModsDir=test-deps
```

可选Goety验证：另放 `goety-2.5.60.6.jar`，启动时加 `-PgoetyHudTests`。
它只用于开发共存验证，不是生产必装依赖。运行目录为 `run/`，不纳入版本管理。
