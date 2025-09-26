// TODO: Update to match your plugin's package name.
package org.wanderdream.plugin.godot.hykb

import android.util.Log
import com.m3839.sdk.achievement.HykbAchievement
import com.m3839.sdk.achievement.listener.HykbAchievementIncrementListener
import com.m3839.sdk.archives.v2.HykbV2GameArchives
import com.m3839.sdk.archives.v2.listener.HykbV2AllArchivesListener
import com.m3839.sdk.archives.v2.listener.HykbV2ArchivesListener
import com.m3839.sdk.login.HykbLogin
import com.m3839.sdk.login.bean.HykbUser
import com.m3839.sdk.login.listener.HykbAntiListener
import com.m3839.sdk.login.listener.HykbUserListener
import com.m3839.sdk.login.listener.HykbV2InitListener
import org.godotengine.godot.Godot
import org.godotengine.godot.plugin.GodotPlugin
import org.godotengine.godot.plugin.SignalInfo
import org.godotengine.godot.plugin.UsedByGodot


class GodotAndroidPlugin(godot: Godot): GodotPlugin(godot) {

    override fun getPluginName() = BuildConfig.GODOT_PLUGIN_NAME

    override fun getPluginSignals(): MutableSet<SignalInfo> {
        return mutableSetOf(
            SignalInfo("login_result", Int::class.javaObjectType, String::class.javaObjectType),
            SignalInfo("cloud_saves", Int::class.javaObjectType, String::class.javaObjectType,String::class.javaObjectType),
            SignalInfo("upload_status", Int::class.javaObjectType, String::class.javaObjectType)
        )
    }

    fun _initSDK() {
        activity?.let{
            HykbLogin.init(it, "40995", 1, object: HykbV2InitListener {
                override fun onSucceed() {
                    Log.i("hykb", "onInitClick onInitSuccess")
                }

                override fun onFailed(code: Int, message: String?) {
                    Log.i(
                        "hykb",
                        "onInitClick onInitError code:" + code + ",message:" + message
                    )
                }
            })

            _init_login()
            _init_anti()
        }
    }

    fun _init_anti() {
        HykbLogin.setAntiListener(object : HykbAntiListener {
            override fun onAnti(code: Int, message: String?) {
                Log.i("hykb", "防沉迷: $code : $message")
            }
        })
    }


    fun _init_login() {
        // 设置快爆用户相关信息监听
        HykbLogin.setUserListener(object : HykbUserListener {
            override fun onLoginSucceed(user: HykbUser) {
                Log.i("hykb", "登录成功 user =  ${user.toString()}");
                emitSignal("login_result", 0, "")
            }

            override fun onLoginFailed(code: Int, message: String?) {
                emitSignal("login_result", 1, message)
                Log.i("hykb", "onLoginClick onLoginFailed ,code:" + code + "，message:" + message)

                if (code == 2005) {

                } else {

                }
            }

            override fun onSwitchUser(user: HykbUser) {

            }
        })
    }
    /**
     * Example showing how to declare a method that's used by Godot.
     *
     * Shows a 'Hello World' toast.
     */
    @UsedByGodot
    fun login() {
        activity?.let {

            HykbLogin.login(it);
        }
    }

    @UsedByGodot
    fun logout() {
        activity?.let{
            HykbLogin.logout(it);
        }
    }

    @UsedByGodot
    fun getUserName():String {
        val user = HykbLogin.getUser()
        return user?.nick ?:""
    }

    @UsedByGodot
    fun getUserId():String {
        val user = HykbLogin.getUser()
        return user?.userId ?:""
    }

    @UsedByGodot
    fun checkLogin():Boolean {
        if (HykbLogin.getUser() != null) {
            Log.i("hykb", "已经登录了")
//                ToastUtil.showToast(it, "登录成功 user = " + HykbLogin.getUser().toString());
            return true
        }else {
            return false
        }
    }

    @UsedByGodot
    fun getCloudSave() {
        val archives = HykbV2GameArchives()
        archives.queryAllArchive(object : HykbV2AllArchivesListener {
            override fun onSuccess(gameArchivesList: MutableList<HykbV2GameArchives?>) {
                Log.i("archive", "gameArchivesList = " + gameArchivesList.size)
                if (gameArchivesList.isEmpty()) {
                    emitSignal("cloud_saves", 2, "没有存档", "")
                    return
                }

                val archiveId = gameArchivesList[0]!!.archivesId
                // 取存档

                val archives = HykbV2GameArchives()
                archives.archivesId = archiveId // 存档ID，整数
                archives.readArchive(object : HykbV2ArchivesListener {
                    override fun onSuccess(gameArchives: HykbV2GameArchives) {
                        Log.i("archive", "取档成功")
                        Log.i("cloudsave","获取到云存档，内容: ${gameArchives.archivesContent}")
                        emitSignal("cloud_saves", 0,"成功", gameArchives.archivesContent)
                    }

                    override fun onFailed(code: Int, message: String?) {
                        Log.i("archive", "code = " + code + " - message = " + message)
                        emitSignal("cloud_saves", 1, message, "")
                    }
                })
            }

            override fun onFailed(code: Int, message: String?) {
                emitSignal("cloud_saves", 1, message, "")
            }
        })


        @UsedByGodot
        fun uploadSaveToCloud(save_path: String) {
            val archives = HykbV2GameArchives()
            archives.setArchivesId(1) //存档ID，整数（V2不能从0开始）
            archives.setArchivesTitle("save") //  存档标题


            archives.archiveFilePath =save_path


// 存档监听
            archives.saveArchive(object : HykbV2ArchivesListener {
                override fun onSuccess(gameArchives: HykbV2GameArchives?) {
                    Log.i("cloudsave","云存档创建成功")
                    emitSignal("upload_status", 0, "")
                }

                override fun onFailed(code: Int, message: String?) {
                    Log.i("cloudsave", "上传云存档错误:$message code:$code")
                    emitSignal("upload_status", 1, message)
                }
            })
        }

    }

    // 成就相关
    @UsedByGodot
    fun unlockAchievement(achievementId:String) {
        activity?.let{
            HykbAchievement.increment(
                it,
                achievementId,
                0,
                object : HykbAchievementIncrementListener {
                    override fun onSucceed() {
                        Log.i("hykb", "激活成就:$achievementId")
                    }

                    override fun onFailed(code: Int, message: String?) {
                        Log.i("hykb", "激活成就失败:$achievementId, $message")
                    }
                })
        }
    }

}

