# 潮声音乐 · Tideline Music

[下载安卓 APK](https://github.com/panqinqiang/tideline-music/releases/download/v1.0/TidelineMusic.apk)

免费、免登录的 Android 音乐播放器。首页输入曲名、歌手或风格，搜索 Openverse 开放音频和自己的曲库。结果可播放、收藏、加入队列并查看更多。点「本地 → 从手机选歌」可一次添加多个文件，支持 HTTPS 音频直链。播放器包含顺序、随机和单曲循环、进度控制、SomaFM 直播与一首离线器乐。

音源范围取决于开放曲库收录和原始媒体地址的可用性。商业平台会员曲库未接入。录音的作者、许可和来源位于「歌曲信息与许可」。收藏、队列和文件授权保存在设备上。

## 构建

Android 8.0 及以上。构建需要 JDK 17、Android SDK Platform 35、Build Tools 35.0.0、Python 3 和 zip。设置 ANDROID_HOME 后运行 bash build.sh，产物为 dist/TidelineMusic.apk。使用 KEYSTORE 与 KS_PASS 指定并保管签名密钥以发布可覆盖安装的更新。未指定密钥时本机会创建开发签名。CI 临时签名适合初版试用。
