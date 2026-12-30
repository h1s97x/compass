# 离线 EGM96 大地水准面模型

应用内 `app/src/main/assets/egm96_15.bin.gz` 用于把 GPS 输出的 WGS-84 椭球高换算为正高（海拔）：

- 来源：NGA EGM96 15 角分全球大地水准面差距网格，经 [PROJ-data](https://github.com/OSGeo/PROJ-data) 转换为 `us_nga_egm96_15.tif`，由 PROJ CDN 分发：<https://cdn.proj.org/us_nga_egm96_15.tif>
- 许可：GeoTIFF Copyright 标记为 `Derived from work by NGA. Public Domain`；PROJ-data 的 `us_nga_README.txt` 标注其许可为 Public Domain，可用于本仓库的 Apache-2.0 工程。
- 网格：721 行 × 1440 列，纬度 +90° 到 −90°、经度 −180° 到 179.75°，步长 0.25°；跨 ±180° 按环形双线性插值。
- 编码：把原始浮点米值乘以 100 四舍五入为 int16 小端（厘米）后 gzip 压缩，共 1,038,961 个网格点（解压后 2,076,480 字节）。
- 换算关系：`正高 H = GPS 椭球高 h − 大地水准面差距 N`。
- 原始 TIFF SHA-256：`db493027562c9b004d7220fa881f5603adada4e1c5029b933fa7de4547b0e78d`
- 压缩资源 SHA-256：`bfa458109acad7327eb518fff659712d9009579ed8136539c06bc5799ea087f7`

加载失败、网格缺失或坐标异常时，界面降级显示「GPS 椭球高」并给出说明，不会阻塞定位结果。
大地水准面模型与 GPS 海拔本身存在米级误差，界面读数仅供参考。
