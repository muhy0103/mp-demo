// 定义组件
const GoodsList = Vue.extend({
  template: `
    <div style="padding: 20px">
      <el-card class="operate-container" shadow="never" style="margin-bottom: 10px">
        <i class="el-icon-tickets"></i>
        <span>商品列表</span>
      </el-card>
      <el-card class="operate-container" shadow="never" style="margin-bottom: 10px">
       <el-form :inline="true" :model="params" size="small">
        <el-form-item label="商品名称">
          <el-input v-model="params.name" placeholder="商品名称"></el-input>
        </el-form-item>
        <el-form-item label="分类">
          <el-input v-model="params.category" placeholder="分类"></el-input>
        </el-form-item>
        <el-form-item label="品牌">
          <el-input v-model="params.brand" placeholder="品牌"></el-input>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="searchFirstPage">查询</el-button>
           <el-button @click="resetForm">重置</el-button>
        </el-form-item>
      </el-form>
      </el-card>
      <div class="add-btn" >
        <el-button type="primary" size="small" @click="beginAdd">新增商品</el-button>
      </div>
      <el-table
          :data="items"
          border
          style="width: 100%">
        <el-table-column
            v-for="h in headers" :key="h.prop"
            :prop="h.prop"
            :label="h.text"
            :width="h.width"
            :align="h.align"
            v-if="h.prop !== 'image' && h.prop !== 'spec'"
        >
        </el-table-column>
        <el-table-column
            v-else-if="h.prop === 'spec'"
            :prop="h.prop"
            :label="h.text"
            :width="h.width"
            :align="h.align"
        >
          <template slot-scope="scope">
            <div v-for="(v, k) in parseJSON(scope.row.spec)">
              {{k}} : {{v}}
            </div>
          </template>
        </el-table-column>
        <el-table-column
            v-else
            :prop="h.prop"
            :label="h.text"
            :width="h.width"
            :align="h.align"
        >
          <template slot-scope="scope">
            <el-image
                style="width: 50px; height: 50px"
                :src="scope.row.image"
                fit="fill"></el-image>
          </template>
    
        </el-table-column>
        <el-table-column align="center" label="操作" :width="160">
          <template slot-scope="scope">
            <el-button type="primary" plain title="修改" icon="el-icon-edit" circle size="mini"
                       @click="handleEdit(scope.$index, scope.row)"></el-button>
            <el-button type="danger" plain title="删除" icon="el-icon-delete" circle size="mini"
                       @click="handleDelete(scope.$index, scope.row)"></el-button>
            <el-tooltip class="item" v-if="scope.row.status === 2" effect="dark" content="上架" placement="top-start">
                <el-button type="success" plain title="上架" aria-label="上架" icon="el-icon-upload2"  circle size="mini"
                       @click="handleUp(scope.row.id)"></el-button>
            </el-tooltip>
            <el-tooltip class="item" v-else effect="dark" content="下架" placement="top-start">
                <el-button type="info" plain title="下架" aria-label="下架" icon="el-icon-download" circle size="mini"
                         @click="handleDown(scope.row.id)"></el-button>
            </el-tooltip>
    
          </template>
        </el-table-column>
      </el-table>
     <el-pagination
            v-show="total > pageSize"
            @current-change="handlePageChange"
            :current-page="params.pageNo"
            style="margin-top: 5px"
            background
            :page-size="pageSize"
            :page-sizes="pageSizes"
            @size-change="handleSizeChange"
            layout="prev, pager, next, total, sizes"
            :total="total">
        </el-pagination>
      <el-dialog title="商品信息" :visible.sync="formVisible" width="440px" style="padding: 0 20px;">
        <el-form :model="item" size="small" label-position="left" :label-width="formLabelWidth">
          <el-form-item label="商品名称" >
            <el-input v-model="item.name" autocomplete="off"></el-input>
          </el-form-item>
          <el-form-item label="商品分类" >
            <el-input v-model="item.category" autocomplete="off"></el-input>
          </el-form-item>
          <el-form-item label="商品品牌" >
            <el-input v-model="item.brand" autocomplete="off"></el-input>
          </el-form-item>
          <el-form-item label="商品价格（分）">
            <el-input type="number" min="1" v-model.number="item.price" autocomplete="off"></el-input>
          </el-form-item>
          <el-form-item label="商品库存">
            <el-input type="number" min="0" v-model.number="item.stock" autocomplete="off"></el-input>
          </el-form-item>
          <el-form-item label="是否广告推广" style="text-align: left">
            <el-switch v-model="item.isAD">
            </el-switch>
          </el-form-item>
          <el-form-item label="商品规格">
            <el-input v-model="item.spec" autocomplete="off"></el-input>
          </el-form-item>
          <el-form-item label="图片地址">
            <el-input v-model.trim="item.image" placeholder="https://… 或 /products/…" autocomplete="off"></el-input>
          </el-form-item>
        </el-form>
        <div slot="footer" class="dialog-footer">
          <el-button @click="formVisible = false">取 消</el-button>
          <el-button type="primary" @click="confirmEdit">确 定</el-button>
        </div>
      </el-dialog>
    </div>
    `,
  data() {
    return {
      pageSize: 5,
      pageSizes: [5, 10, 20, 50, 100, 200],
      headers: [
        {prop: "id", text: "ID", width: 120, align: "center"},
        {prop: "name", text: "商品名称", width: 0, align: "center"},
        {prop: "category", text: "分类", width: 100, align: "center"},
        {prop: "brand", text: "品牌", width: 100, align: "center"},
        {prop: "price", text: "价格（分）", width: 100, align: "center"},
        {prop: "stock", text: "库存", width: 65, align: "center"},
        {prop: "image", text: "图片", width: 80, align: "center"},
        {prop: "spec", text: "规格", width: 180, align: "center"},
      ],
      items: [],
      total: 0,
      requestNo: 0,
      formVisible: false, // 是否显示表单
      formLabelWidth: "100px", // 表单label宽度
      item: {isAD: false, image: ""}, // 商品表单
      isEdit: false, // 是否是更新
      params:{
        pageNo: 1,
        pageSize: 5
      }, //  查询条件
    }
  },
  created() {
    this.query();
  },

  methods: {
    searchFirstPage(){
      this.params.pageNo = 1;
      this.query();
    },
    resetForm(){
      this.params = {pageNo: 1, pageSize: this.pageSize};
      this.query();
    },
    handlePageChange(p){
      this.params.pageNo = p;
      this.query();
    },
    handleSizeChange(s){
      this.pageSize = s;
      this.params.pageNo = 1;
      this.params.pageSize = s;
      this.query();
    },
    beginAdd(){
      this.isEdit = false;
      this.item = {status: 2, isAD: false, spec: "", image: ""};
      this.formVisible = true;
    },
    query(){
      const request = ++this.requestNo;
      let params = {};
      Object.keys(this.params).forEach(k => {
        if(this.params[k] && (this.params[k]+"").trim()){
          params[k] = (this.params[k]+"").trim();
        }
      })
      axios.get("/items/page", {params})
        .then(resp => {
          if (request !== this.requestNo) return;
          this.items = resp.data.list;
          this.total = parseInt(resp.data.total);
        })
        .catch(err => {
          if (request !== this.requestNo) return;
          this.items = [];
          this.total = 0;
          this.$message.error(util.errorMessage(err));
        });
    },
    handleEdit(v1, v2) {
      if(v2.status === 1){
        this.$message({
          message: '上架的商品不能修改，请先下架！',
          type: 'error'
        });
        return;
      }
      this.isEdit = true;
      this.item = JSON.parse(JSON.stringify(v2));
      this.formVisible = true;
    },
    handleDelete(v1, v2) {
      if(v2.status === 1){
        this.$message({
          message: '上架的商品不能删除，请先下架！',
          type: 'error'
        });
        return;
      }
      this.$confirm('此操作将永久删除商品信息, 是否继续?', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      }).then(() => {
        this.deleteById(v2.id);
      }).catch(() => {
        this.$message({
          type: 'info',
          message: '已取消删除'
        });
      });
    },
    confirmEdit(){
      if (![this.item.name, this.item.category, this.item.brand, this.item.image].every(v => v && v.trim())) {
        this.$message.error("请填写商品名称、分类、品牌和图片地址");
        return;
      }
      if (!/^(https?:\/\/|\/(?!\/))/.test(this.item.image) || !Number.isInteger(this.item.price) ||
          this.item.price < 1 || !Number.isInteger(this.item.stock) || this.item.stock < 0) {
        this.$message.error("请检查图片地址、价格（分）和库存");
        return;
      }
      if(this.isEdit){
        axios.put("/items", this.item)
          .then(resp => {
            this.$message({
              message: '更新成功',
              type: 'success'
            });
            this.formVisible = false;
            this.query();
          })
          .catch(err => {
            this.$message({
              message: util.errorMessage(err),
              type: 'error'
            });
            console.log(err);
          })
      }else{
        axios.post("/items", this.item)
          .then(resp => {
            this.$message({
              message: '新增成功',
              type: 'success'
            });
            this.formVisible = false;
            this.query();
          })
          .catch(err => {
            this.$message({
              message: util.errorMessage(err),
              type: 'error'
            });
            console.log(err);
          })
      }

    },
    deleteById(id){
      axios.delete("/items/" + id)
        .then(() => {
          this.$message({
            type: 'success',
            message: '删除成功!'
          });
          this.query();
        })
        .catch(err => {
          this.$message({
            type: 'error',
            message: '删除失败!'
          });
          console.log(err);
        })
    },
    handleUp(id){
      this.updateStatus(id, 1);
    },
    handleDown(id){
      this.updateStatus(id, 2);
    },
    updateStatus(id, status){
      let action = status === 1 ? "上架" : "下架";

      axios.put("/items/status/" + id + "/" + status)
        .then(() => {
          this.$message({
            type: 'success',
            message: action + '成功!'
          });
          this.query();
        })
        .catch(err => {
          this.$message({
            type: 'error',
            message: action +'失败!'
          });
          console.log(err);
        })
    },
    parseJSON(str){
      return util.spec(str);
    }
  }
});