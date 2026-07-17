import { createApp } from 'vue'
import App from './App.vue'
import router from './router'

// Vant 全局样式
import 'vant/lib/index.css'

// Vant 组件全局注册（门店端需要的组件）
import {
  NavBar,
  Tag,
  Icon,
  Loading,
  Button,
  Toast,
  Dialog,
  Tab,
  Tabs,
  Card,
  Cell,
  CellGroup,
  Empty,
  PullRefresh,
  ActionSheet,
  Overlay,
  NoticeBar,
  Popup,
  Picker,
  Search,
  Badge,
  List,
  Tabbar,
  TabbarItem,
  Switch,
  Field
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
app.use(Tab)
app.use(Tabs)
app.use(Card)
app.use(Cell)
app.use(CellGroup)
app.use(Empty)
app.use(PullRefresh)
app.use(ActionSheet)
app.use(Overlay)
app.use(NoticeBar)
app.use(Popup)
app.use(Picker)
app.use(Search)
app.use(Badge)
app.use(List)
app.use(Tabbar)
app.use(TabbarItem)
app.use(Switch)
app.use(Field)

app.use(router)
app.mount('#app')
