export default [
  {
    path: 'FileUploadTest',
    name: 'FileUploadTest',
    component: () => import('@/views/sysModule/test/FileUploadTest.vue'),
    meta: { title: '文件上传测试', icon: 'Upload', requiresAuth: true }
  }
]