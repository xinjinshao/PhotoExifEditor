# PhotoExifEditor

一个使用 Kotlin 与 Jetpack Compose 编写的 Android 照片 EXIF 编辑器，界面风格参考 WallpaperChanger。

## 功能

- 通过系统文件选择器编辑单张照片。
- 选择文件夹后按文件名载入第一张照片，并可将改动批量应用到该文件夹的全部照片。
- 编辑拍摄时间、GPS 坐标、相机品牌、型号和图片描述。
- 在应用内 Google 地图点击选点并回填 GPS。
- 支持简体中文和英文，跟随系统语言自动切换。
- 使用 Storage Access Framework，不请求宽泛的存储权限。

## 构建

1. 使用 Android Studio 打开项目，使用 JDK 17。
2. 在 Google Cloud Console 启用 **Maps SDK for Android** 并创建 Android API Key。
3. 在不提交到 Git 的 `local.properties` 中加入：

   ```properties
   sdk.dir=C\:\\Users\\your-name\\AppData\\Local\\Android\\Sdk
   MAPS_API_KEY=your_api_key
   ```

4. 运行 `./gradlew assembleDebug`（Windows 使用 `gradlew.bat assembleDebug`）。

没有配置 Key 时，EXIF 编辑功能仍可使用，但地图底图不会加载。

## 文件格式说明

AndroidX ExifInterface 可读取多种图片格式，但当前稳定支持写入 JPEG、PNG 与 WebP。不同相册或云盘提供方也可能只授予只读权限；批量操作会报告实际成功数量。
