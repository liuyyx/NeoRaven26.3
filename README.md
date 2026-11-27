# NeoRaven

NeoRaven 的 Minecraft 26.3 多加载器移植，支持 Fabric 与 NeoForge，使用 Java 25 和 Mojang 官方映射。

## 构建

设置 `JAVA_HOME` 为 JDK 25，然后运行：

```bat
gradlew.bat --no-daemon --console=plain :fabric:build :neoforge:build
```

产物：

- `fabric/build/libs/neoraven-fabric-26.3-1.0.0.jar`
- `neoforge/build/libs/neoraven-neoforge-26.3-1.0.0.jar`

首次构建需要下载 NeoForm/NeoForge 等依赖；本机已有完整缓存时可加 `--offline`。

## 安装

将对应加载器的 jar 放入 Minecraft 26.3 实例的 `mods/`。Fabric 需要 Fabric Loader 0.19.5 或更高版本，不依赖 Fabric API。ViaFabricPlus 5.1.0 是可选依赖，用于旧协议服务器支持。

- 配置目录：`.minecraft/keystrokes/`
- 命令：游戏里输入 `.help`
- 仅用于学习研究，与 Mojang / Microsoft / Hypixel 无关，使用风险自负。

## 特别鸣谢

- [OpenB4](https://codeberg.org/abusez/OpenB4/releases)
- [OpenOnyx](https://github.com/OpenAi-Italian-Industries/OpenOnyx)
- [OpenExpo](https://github.com/NoHackClient/OpenExpo)
- [OpenSlinky](https://github.com/Skid-Technology/OpenSlinky)
- Epsilon / NekoyaHouse（26.3 多加载器与渲染基础设施，GPL-3.0，详见 `NOTICE.md`）

没有这些开源项目，就不会有现在的 NeoRaven。
