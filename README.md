# RecyclerDemo 联系人管理

Java Android 练习项目：联系人增删改查、姓名/电话搜索、滑动删除和撤销。

## 使用

- 登录页保留原来的本地登录标记演示，不包含服务端身份认证。
- 点击“新增”，填写姓名（必填）和电话（选填）；点击联系人行可编辑。
- 搜索框按姓名（忽略大小写）或电话包含匹配。
- 左右滑动删除；数据库写入成功后显示 Snackbar，点击“撤销”恢复最近删除的联系人。
- 联系人保存在 Room，重启应用仍可读取。旧版临时示例列表不包含持久数据，无须迁移。
- 新增/编辑弹窗点击头像或“设置头像”，可拍照或恢复默认头像；照片存入应用私有目录，路径写入 Room，重启仍可展示。
- 联系人默认头像由 Glide 加载 DiceBear，按稳定 ID 生成；离线时显示本地占位图。

## 职责与数据流

`MainActivity → ContactsViewModel → ContactRepository → RoomContactRepository → ContactDao → Room`

`Room LiveData → ViewModel 搜索与状态快照 → Activity → ListAdapter.submitList → DiffUtil`

- `Contact`：不可变联系人实体，UUID 主键、姓名、电话、头像地址、创建时间。
- `ContactDao / ContactDatabase`：SQL 读写与应用级数据库单例。
- `RoomContactRepository`：后台串行写入，更新成功后清理被替换的旧照片，主线程回传写入结果；只持有 Application Context，不持有 Activity/View。
- `ContactsViewModel`：列表状态、搜索条件、输入校验、写入防重复、最近一次删除的撤销。
- `ContactsUiState`：只读列表快照、加载/内容/错误状态、搜索词、写入中标记。
- `ContactAdapter`：按 ID 比较身份、按内容比较变更；绑定姓名/电话/头像。
- `MainActivity`：列表渲染、搜索输入、滑动手势和 Snackbar。
- `ContactEditorDialog`：编辑草稿、拍照权限、TakePicture/FileProvider、头像预览；旋转后恢复草稿和待返回照片路径。
- `AvatarFiles`：只在应用私有 avatars 目录创建/删除照片；弹窗取消编辑时清理新照片，Repository 替换保存成功后清理旧照片。

删除以 ID 操作，不使用搜索结果的位置索引修改源数据。撤销保留原 ID、头像地址和创建时间，Room 查询恢复排序；旧 Snackbar 通过 ID 校验，不会恢复另一条最近删除记录。数据源尚未写入成功时不展示删除成功提示。

## 验证

使用 Android Studio 配置的 JDK，或在当前终端设置 JAVA_HOME 指向兼容 JDK：

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
.\gradlew.bat :app:connectedDebugAndroidTest
.\gradlew.bat :app:lintDebug
```

- 本地 JUnit：搜索与清空、姓名校验、增改保留 ID、搜索后删除撤销、旧撤销操作过滤、写入失败、重复提交拦截、状态快照、DiffUtil 身份/内容比较。
- `ContactDatabaseTest`：真实 Room 文件关闭重开、修改、删除和恢复；使用独立临时数据库并在结束后清理。
- `ContactsFlowTest`：Espresso 操作新增、编辑、搜索、滑动删除、撤销、Activity 重建和重新打开；只清理该测试新建的联系人，不清空用户数据。
- `ContactAvatarTest`：拦截相机 Intent 并写入测试 JPEG，验证照片路径入库、编辑草稿重建、重新打开、默认头像重置及草稿文件清理；不依赖真实相机拍摄。

## 当前边界

联系人持久化；搜索词与待撤销记录保留在 ViewModel 中，旋转可保留，进程死亡后不恢复。只支持撤销最近一次删除。搜索在内存过滤全部联系人，适合小规模本地通讯录；大量数据可进一步使用 SQL 查询和 Paging。数据库当前为 v1，后续结构变更应添加迁移，不采用破坏性重建。

拍照通过 TakePicture 返回文件结果，默认头像由 DiceBear 生成、Glide 加载；不提供相册入口。删除联系人时保留照片以支持撤销，当前尚未实现不可撤销照片和进程异常退出草稿的定期清理。
