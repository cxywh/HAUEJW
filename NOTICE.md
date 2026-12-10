# 声明（NOTICE）

**教务助手（HAUEJW）** —— 河南工程学院教务系统的第三方安卓客户端，个人学习项目。

## 不做什么

- 不修改学校服务器上的任何数据，只读取课表、成绩、考试信息
- 不绕过任何权限控制：所有数据都用你自己的账号正常登录后获取
- 不收集、不上传任何个人信息：账号密码只在你手机本地加密保存（Android Keystore 派生密钥 AES-GCM），课表缓存在本机
- 不包含统计分析、广告或第三方追踪

## 使用限制

- 仅供个人学习与自用，禁止商业用途，禁止售卖与打包分发
- 请使用自己的账号登录，不要分享账号或登录会话
- 学校系统改版后应用可能失效，请以学校官方系统为准

## 风险自负

- 本项目与河南工程学院无任何隶属关系，非官方客户端
- 使用本工具产生的一切后果由使用者自行承担

## 授权状态

未附开源许可证，保留所有权利（All rights reserved）。

## 第三方组件

- Jetpack Compose / AndroidX（Apache-2.0）
- Kotlin 标准库（Apache-2.0）
- Oswald 字体（SIL Open Font License 1.1），用于界面的数字与拉丁标签，
  许可证全文见 `dev/fonts/OFL.txt`，字体文件 `app/src/main/res/font/oswald_*.ttf`
- Zpix（最像素）字体，作者 SolidZORO，仅在「方块」皮肤下用于中文正文，
  字体文件 `app/src/main/res/font/zpix.ttf`（未做任何修改，按授权要求保持原样）。
  来源 https://github.com/SolidZORO/zpix-pixel-font ，**非开源授权**：个人项目与教育项目免费，
  商业用途需向作者购买授权；授权条款禁止修改、反编译、转换与拆分字体文件。
  本项目仅供个人学习自用，符合「个人项目免费」的授权范围。
- Press Start 2P 字体，作者 CodeMan38，SIL Open Font License 1.1，
  仅在「方块」皮肤下用于 ≥15sp 的数字标题，字体文件 `app/src/main/res/font/press_start_2p.ttf`
  （来源 https://fonts.google.com/specimen/Press+Start+2P ）
