const routes = [
  {
    path: '/',
    component: () => import('@/layouts/MainLayout.vue'),
    children: [
      { path: '', name: 'welcome', component: () => import('@/pages/IndexPage.vue') },
      {
        path: 'records/new',
        name: 'new-record',
        component: () => import('@/pages/FlightRecordPage.vue'),
        meta: { requiresGuest: true },
      },
      { path: 'second', redirect: '/records/new' },
    ],
  },

  // Always leave this as last one,
  // but you can also remove it
  {
    path: '/:catchAll(.*)*',
    component: () => import('@/pages/ErrorNotFound.vue'),
  },
]

export default routes
