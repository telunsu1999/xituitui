import { createApp } from 'vue'
import App from './App.vue'
import router from './router'

// Vant 全局样式
import 'vant/lib/index.css'

// Vant 组件全局注册（手动注册，保持与用户端一致）
import {
  NavBar,
  Tag,
  Icon,
  Loading,
  Button,
  Toast,
  Dialog,
  Switch,
  Tab,
  Tabs,
  Card,
  Cell,
  CellGroup,
  Empty,
  PullRefresh,
  Overlay,
  NoticeBar,
  Field,
  Picker,
  Popup,
  ActionSheet,
  Badge
} from 'vant'

// 全局样式
import './assets/main.css'

const app = createApp(App)

// 注册 Vant 组件
app.use(NavBar)
app.use(Tag)
app.use(Icon)
app.use(Loading)
app.use(Button)
app.use(Toast)
app.use(Dialog)
app.use(Switch)
app.use(Tab)
app.use(Tabs)
app.use(Card)
app.use(Cell)
app.use(CellGroup)
app.use(Empty)
app.use(PullRefresh)
app.use(Overlay)
app.use(NoticeBar)
app.use(Field)
app.use(Picker)
app.use(Popup)
app.use(ActionSheet)
app.use(Badge)

app.use(router)
app.mount('#app')
