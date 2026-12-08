import { createApp } from 'vue'
import { createPinia } from 'pinia'
import './styles/reset.scss'
import App from './App.vue'
import router from './router'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import './styles/element-theme.scss'
import './styles/list-page.scss'
import './styles/font.scss'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import { setupDirectives } from './directives'

export async function bootstrap() {
  const app = createApp(App)
  const pinia = createPinia()

  for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
    app.component(key, component)
  }

  app.use(pinia)
  setupDirectives(app)
  app.use(router)
  app.use(ElementPlus, { locale: zhCn })

  return app
}
