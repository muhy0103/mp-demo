const menu = {
  template: ` 
    <el-menu :default-active="active" :collapse="isCollapse" :active-text-color="util.theme.menuColor" :background-color="util.theme.menuBGC" text-color="#fff">
        <el-menu-item :index="'' + (i+1)" v-for="(m,i) in menus" :key="i"  @click="route(m.path, i+1)" v-if="!m.submenus || m.submenus.length == 0">
            <i :class="m.icon"></i>
            <span slot="title">{{m.name}}</span>
        </el-menu-item>
        <el-submenu :index="'' + (i+1)" v-else>
            <template slot="title">
                <i :class="m.icon"></i>
                <span slot="title">{{m.name}}</span>
            </template>  
            <el-menu-item v-for="(sm,j) in m.submenus" :index="i + '-' + (j+1)" :key="j" @click="route(m.path+sm.path, i + '-' + (j+1))">
                &nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;&nbsp;{{sm.name}}
            </el-menu-item>
        </el-submenu>
    </el-menu>
    `,
  data() {
    return {
      isCollapse: false,
      menus: [],
      active: "1",
      util,
    }
  },
  methods: {
    route(path, index) {
      location.hash = path;
    }
  },
  created() {
    this.menus = [{name: "商品管理", icon: "el-icon-goods", path: "/goods/list"}];
  }
};
Vue.component("menu-list", menu);
