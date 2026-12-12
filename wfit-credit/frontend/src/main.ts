import { createApp } from 'vue'
import { createPinia } from 'pinia'
import Antd from 'ant-design-vue'

import 'ant-design-vue/dist/reset.css'
import '@/styles/global.css'

import App from '@/App.vue'
import { registerDirectives } from '@/directive'
import router from '@/router'

const app = createApp(App)
app.use(createPinia())
app.use(router)
app.use(Antd)
registerDirectives(app)
app.mount('#app')
