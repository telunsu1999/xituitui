import { createApp } from 'vue'
import App from './App.vue'
import router from './router'

// Vant 全局样式
import 'vant/lib/index.css'

// Vant 组件全局注册（手动注册，避免 auto-import 的兼容性问题）
import {
  Search, NoticeBar, Swipe, SwipeItem, Grid, GridItem,
  NavBar, Tag, Icon, Loading, Popup, DatePicker, Button,
  Toast, Dialog, Steps, Step, Card, Tabs, Tab, Empty, Rate
} from 'vant'

// 全局样式
import './assets/main.css'

const app = createApp(App)

// 注册 Vant 组件
app.use(Search)
app.use(NoticeBar)
app.use(Swipe)
app.use(SwipeItem)
app.use(Grid)
app.use(GridItem)
app.use(NavBar)
app.use(Tag)
app.use(Icon)
app.use(Loading)
app.use(Popup)
app.use(DatePicker)
app.use(Button)
app.use(Toast)
app.use(Dialog)
app.use(Rate)
app.use(Steps)
app.use(Step)
app.use(Card)
app.use(Tabs)
app.use(Tab)
app.use(Empty)

app.use(router)
app.mount('#app')
