package com.ioslauncher.launcher.data

import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.os.Parcel
import android.os.Parcelable

data class AppInfo(
    val packageName: String,
    val label: String,
    val icon: Drawable? = null,
    val intent: android.content.Intent? = null,
    val isSystemApp: Boolean = false,
    val isHidden: Boolean = false,
    val position: Int = -1,
    val folderId: String? = null
) : Parcelable {
    constructor(parcel: Parcel) : this(
        packageName = parcel.readString()!!,
        label = parcel.readString()!!,
        icon = parcel.readParcelable(Drawable::class.java.classLoader),
        intent = parcel.readParcelable(android.content.Intent::class.java.classLoader),
        isSystemApp = parcel.readByte() != 0.toByte(),
        isHidden = parcel.readByte() != 0.toByte(),
        position = parcel.readInt(),
        folderId = parcel.readString()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(packageName)
        parcel.writeString(label)
        parcel.writeParcelable(icon, flags)
        parcel.writeParcelable(intent, flags)
        parcel.writeByte(if (isSystemApp) 1 else 0)
        parcel.writeByte(if (isHidden) 1 else 0)
        parcel.writeInt(position)
        parcel.writeString(folderId)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<AppInfo> {
        override fun createFromParcel(parcel: Parcel): AppInfo = AppInfo(parcel)
        override fun newArray(size: Int): Array<AppInfo?> = arrayOfNulls(size)
    }

    fun toResolveInfo(pm: android.content.pm.PackageManager): ResolveInfo? {
        return try {
            pm.getPackageInfo(packageName, 0).let { info ->
                ResolveInfo().apply {
                    activityInfo = info.applicationInfo
                    priority = 0
                }
            }
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        fun fromResolveInfo(resolveInfo: ResolveInfo, pm: android.content.pm.PackageManager): AppInfo {
            val appInfo = resolveInfo.activityInfo.applicationInfo
            val isSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
            val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            return AppInfo(
                packageName = appInfo.packageName,
                label = resolveInfo.loadLabel(pm).toString(),
                icon = resolveInfo.loadIcon(pm),
                intent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
                    addCategory(android.content.Intent.CATEGORY_LAUNCHER)
                    setPackage(appInfo.packageName)
                    setClassName(appInfo.packageName, resolveInfo.activityInfo.name)
                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED
                },
                isSystemApp = isSystem || isUpdatedSystem
            )
        }
    }
}

data class FolderInfo(
    val id: String,
    val name: String,
    val apps: MutableList<AppInfo> = mutableListOf(),
    val position: Int = -1
) : Parcelable {
    constructor(parcel: Parcel) : this(
        id = parcel.readString()!!,
        name = parcel.readString()!!,
        apps = parcel.createTypedArrayList(AppInfo.CREATOR)!!.toMutableList(),
        position = parcel.readInt()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeString(id)
        parcel.writeString(name)
        parcel.writeTypedList(apps)
        parcel.writeInt(position)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<FolderInfo> {
        override fun createFromParcel(parcel: Parcel): FolderInfo = FolderInfo(parcel)
        override fun newArray(size: Int): Array<FolderInfo?> = arrayOfNulls(size)
    }
}

data class HomeScreenLayout(
    val pages: List<HomeScreenPage> = emptyList(),
    val dockApps: List<AppInfo> = emptyList(),
    val folders: List<FolderInfo> = emptyList()
) : Parcelable {
    constructor(parcel: Parcel) : this(
        pages = parcel.createTypedArrayList(HomeScreenPage.CREATOR)!!,
        dockApps = parcel.createTypedArrayList(AppInfo.CREATOR)!!,
        folders = parcel.createTypedArrayList(FolderInfo.CREATOR)!!
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeTypedList(pages)
        parcel.writeTypedList(dockApps)
        parcel.writeTypedList(folders)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<HomeScreenLayout> {
        override fun createFromParcel(parcel: Parcel): HomeScreenLayout = HomeScreenLayout(parcel)
        override fun newArray(size: Int): Array<HomeScreenLayout?> = arrayOfNulls(size)
    }
}

data class HomeScreenPage(
    val apps: List<AppInfo> = emptyList(),
    val pageIndex: Int = 0
) : Parcelable {
    constructor(parcel: Parcel) : this(
        apps = parcel.createTypedArrayList(AppInfo.CREATOR)!!,
        pageIndex = parcel.readInt()
    )

    override fun writeToParcel(parcel: Parcel, flags: Int) {
        parcel.writeTypedList(apps)
        parcel.writeInt(pageIndex)
    }

    override fun describeContents(): Int = 0

    companion object CREATOR : Parcelable.Creator<HomeScreenPage> {
        override fun createFromParcel(parcel: Parcel): HomeScreenPage = HomeScreenPage(parcel)
        override fun newArray(size: Int): Array<HomeScreenPage?> = arrayOfNulls(size)
    }
}