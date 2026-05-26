<script>
import { getWorkspace } from '@/common/role.js'
import { saveUserInfo } from '@/common/jwt.js'
import request from '@/common/request.js'

export default {
  globalData: {
    workspace: 'driver',
    roleCode: ''
  },
  onLaunch: function() {
    const token = uni.getStorageSync('token')
    if (token) {
      var info = saveUserInfo(token)
      if (info) {
        this.globalData.roleCode = info.roleCode
        this.globalData.workspace = getWorkspace()
        this.syncProfile(info.id)
      }
    }
  },
  methods: {
    async syncProfile(userId) {
      try {
        var r = await request.get('/user/' + userId + '/detail')
        var u = (r.data && r.data.user) || {}
        var stored = {}
        try { stored = JSON.parse(uni.getStorageSync('userInfo') || '{}') } catch (e) {}
        if (u.avatar) stored.avatar = u.avatar
        if (u.phone) stored.phone = u.phone
        if (u.realName) stored.realName = u.realName
        uni.setStorageSync('userInfo', JSON.stringify(stored))
      } catch (e) {}
    }
  }
}
</script>

<style>
@import './common/app.css';
</style>