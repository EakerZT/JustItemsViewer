# JIV 自建 Maven 发布

JIV 的测试版发布到 Reposilite，正式版继续发布到 Maven Central。两边使用同一组坐标：`io.github.eakerzt:jiv-26.1.2-neoforge`。当前项目版本为 `0.0.1-alpha-7`。

发布地址为 `https://maven.eaker.xyz/releases`。仓库中已有 `0.0.1-alpha-6`；本次更新使用新版本 `0.0.1-alpha-7`，保留已有版本。2026-11-23 已发布 alpha-7，主包、源码包、Javadoc、POM 与 Gradle 模块元数据均完成匿名下载及 SHA-256／SHA-1 校验；仓库 latest／release 已更新，alpha-6 保留。历史版本曾通过加密 SSH 通道发布，`http://101.132.237.79:8080/releases` 是同一仓库的历史读取入口。

## 本地发布

使用 Java 25。在用户级 `~/.gradle/gradle.properties` 中配置发布凭据，属性名区分大小写；示例见 [eaker-publishing.properties.example](eaker-publishing.properties.example)。保留已有 Central 和 GPG 配置，真实凭据不要提交到 Git。

```properties
EakerUsername=jiv-publisher
EakerPassword=替换为发布Token
```

本地检查并发布测试版：

```powershell
.\gradlew.bat build -PpublishTarget=eaker
.\gradlew.bat publishToEaker -PpublishTarget=eaker
```

自建仓库发布无需 GPG。正式版修改 `gradle.properties` 的 `modVersion` 后，执行原来的 Central 发布流程：

```powershell
.\gradlew.bat publishToMavenCentral -PpublishTarget=central
```

默认目标仍是 Central，不会按版本后缀自动切换。Central 继续签名，上传后在 Portal 手动确认发布。

## 使用者添加依赖

在模组工程的 `build.gradle.kts` 中添加：

```kotlin
repositories {
    mavenCentral()
    maven {
        url = uri("https://maven.eaker.xyz/releases")
        content { includeGroup("io.github.eakerzt") }
    }
}

dependencies {
    compileOnly("io.github.eakerzt:jiv-26.1.2-neoforge:0.0.1-alpha-7")
    runtimeOnly("io.github.eakerzt:jiv-26.1.2-neoforge:0.0.1-alpha-7")
}
```

如果项目在 `settings.gradle.kts` 中集中管理仓库，将仓库声明放入 `dependencyResolutionManagement.repositories`。公开读取无需 Token。完整模组 JAR 同时包含 API 和实现。同版本覆盖后，使用方应刷新依赖缓存（Gradle 使用 `--refresh-dependencies`），以免继续加载旧产物。

## 服务器管理

部署目录为 `/opt/reposilite`，Compose 文件为 `/opt/reposilite/compose.yaml`。Reposilite 使用固定版本 `3.6.3`，数据保存在 Docker 命名卷中，仅监听宿主机 `127.0.0.1:8081`；Nginx 在 443 端口提供域名 HTTPS，在 8080 端口提供 HTTP，并转发 WebSocket。容器设置为随 Docker 自动重启。

公开下载地址为 `http://101.132.237.79:8080/releases`，云安全组已放行入站 TCP 8080。此端口不再提供 HTTPS，Gradle 消费项目需要显式允许 HTTP。发布凭据仍通过 443 HTTPS 或下面的 SSH 隧道传输。

```bash
cd /opt/reposilite
docker compose ps
docker compose logs --tail=100
docker compose restart
nginx -t
```

Docker 镜像加速配置保存在 `/etc/docker/daemon.json`。若加速站拒绝该镜像，可使用官方 `ghcr.io/dzikoysk/reposilite:3.6.3`；部署时已下载官方镜像并校验内容后离线导入。

管理凭据保存在服务器 `/opt/reposilite/credentials.json`（仅 root 可读）。`jiv-publisher` 只授予 `/releases/io/github/eakerzt/` 下的读写权限；管理员 Token 用于仓库管理。初始化的临时管理员 Token 在正式凭据生成后移除。

备份应覆盖 Compose、凭据、Reposilite 数据卷和 `/etc/nginx`、`/etc/letsencrypt`。备份数据卷前停止容器，避免复制中的数据库不一致。不要执行 `docker compose down -v`，该命令会删除仓库数据卷。

## 网络故障时发布

若公网 HTTPS 握手失败，服务器内的仓库仍可使用。可以建立仅绑定本机的 SSH 转发：

```powershell
ssh -N -L 127.0.0.1:18080:127.0.0.1:8081 root@maven.eaker.xyz
```

保持该终端运行，在另一终端发布：

```powershell
.\gradlew.bat publishToEaker -PpublishTarget=eaker "-PeakerRepositoryUrl=http://127.0.0.1:18080/releases"
```

此发布命令中的 HTTP 仅用于本机回环，远程流量经过 SSH 加密。JIV 发布配置只允许对 `127.0.0.1` 和 `localhost` 使用 HTTP。公开依赖下载则使用上面的公网 IP HTTP 地址，无需发布凭据。

同版本以后补发 Central 时，应保留本次源码提交、依赖和构建产物，确保两个仓库中的 JAR、POM 和模块元数据一致；修改内容时递增版本。
