# 构建与运行

## 环境

- JDK 25（Fabric Loom / NeoForm 工具链）
- Gradle 9.2.1（仓库已带 wrapper）
- Linux 或 Windows；本仓库的构建与运行验证在 Linux + Vulkan 后端完成

## 构建

Windows：

```bat
gradlew.bat --no-daemon --console=plain :fabric:build :neoforge:build
```

Linux / macOS：

```bash
JAVA_HOME=/path/to/jdk-25 sh ./gradlew --no-daemon --console=plain :fabric:build :neoforge:build
```

产物：

- `fabric/build/libs/neoraven-fabric-26.3-<version>.jar`
- `neoforge/build/libs/neoraven-neoforge-26.3-<version>.jar`

首次构建会下载 Minecraft/NeoForm/NeoForge 依赖。仓库外建议把临时构建目录放在 `/tmp`，避免污染工作区：

```bash
rsync -a --exclude .git --exclude .gradle --exclude build . /tmp/nrav-build/
cd /tmp/nrav-build
JAVA_HOME=/path/to/jdk-25 sh ./gradlew --no-daemon --console=plain :fabric:compileJava
```

## NeoForge Maven 镜像

`maven.neoforged.net` 在部分网络不可达。可将下面的 init 脚本放在 `/tmp`，并通过 `--init-script` 使用：

```groovy
def redirect = { repo ->
    if (!(repo instanceof org.gradle.api.artifacts.repositories.MavenArtifactRepository)) return
    def url = repo.url.toString()
    if (url.startsWith('https://maven.neoforged.net/')) {
        repo.url = url.replace('https://maven.neoforged.net/', 'https://neoforged.forgecdn.net/')
    }
}
gradle.allprojects { p ->
    p.repositories.withType(org.gradle.api.artifacts.repositories.MavenArtifactRepository).configureEach(redirect)
    p.plugins.withId('net.neoforged.moddev') {
        p.dependencies.add('neoFormRuntimeExternalTools',
                'net.neoforged.installertools:binarypatcher:4.0.17:fatjar')
    }
}
gradle.settingsEvaluated { s ->
    s.pluginManagement.repositories.withType(org.gradle.api.artifacts.repositories.MavenArtifactRepository).configureEach(redirect)
    s.dependencyResolutionManagement.repositories.withType(org.gradle.api.artifacts.repositories.MavenArtifactRepository).configureEach(redirect)
}
```

镜像的 `releases`、`mojang-meta` 路径与官方仓库一致；`binarypatcher` 的 fatjar 需要显式加入 NFRT 的 artifact manifest。

## 运行客户端

```bash
JAVA_HOME=/path/to/jdk-25 sh ./gradlew --no-daemon --console=plain :fabric:runClient
```

无显示器时 Loom 会尝试 `xvfb-run`；在仅有 X11/XWayland 的机器上可用一个转发脚本把参数直接交给目标命令：

```sh
#!/bin/sh
case "$1" in -h|--help|-V|--version) exit 0 ;; esac
while [ $# -gt 0 ]; do
  case "$1" in
    -a) shift ;;
    -s|-f|-n|-p|-e) shift 2 ;;
    --*) shift ;;
    *) break ;;
  esac
done
exec "$@"
```

将脚本放入 `PATH` 并命名为 `xvfb-run` 即可。

## 26.3 渲染路径

- GUI 渲染使用 RenderPearl/Lumin 管线，Vulkan 与 OpenGL 后端共用。
- 旧 Onyx GLSL 120 着色器不再参与 GUI 绘制；`Blur` 的玻璃背景由 `BlurShader` 的 RenderPearl 全屏 pass 完成。
- 自定义天空默认走 RenderPearl 全屏 pass（Vulkan/OpenGL 通用），并会抑制原版云层；旧 GL 穹顶仅作为管线编译失败时的回退。
- 其余仍依赖 OpenGL 的后端特性会在 Vulkan 下自动禁用，而不是调用无上下文的 GL 函数。
