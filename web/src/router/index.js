import {createRouter, createWebHistory} from 'vue-router'
import AdminLayout from "@/views/layout/AdminLayout.vue";
import StudentLayout from "@/views/layout/StudentLayout.vue";

const router = createRouter({
    history: createWebHistory(),
    routes: getRoutes()
})

function getRoutes() {
    let defaultRoutes = [
        // 管理端路由
        {
            path: '/admin',
            name: 'admin',
            component: AdminLayout,
            redirect: "/admin/home",
            children: [
                {
                    path: "home",
                    name: "admin-home",
                    component: () => import('../views/admin/Home.vue')
                },
                {
                    path: 'editCurrentUser',
                    name: 'admin-editCurrentUser',
                    component: () => import('../views/EditCurrentUser.vue')
                },
                {
                    path: 'editPassword',
                    name: 'admin-editPassword',
                    component: () => import('../views/EditPassword.vue')
                },
                {
                    path: 'admin',
                    name: 'Admin',
                    component: () => import('../views/admin/AdminManage.vue')
                },
                {
                    path: 'student',
                    name: 'admin-student',
                    component: () => import('../views/admin/StudentManage.vue')
                },
                {
                    path: 'question',
                    name: 'admin-question',
                    component: () => import('../views/admin/QuestionManage.vue')
                },
                {
                    path: 'textQuestions',
                    component: () => import('../views/admin/TextQuestions.vue')
                },
                {
                    path: 'importStudents',
                    component: () => import('../views/admin/ImportStudents.vue')
                },
                {
                    path: 'exam',
                    name: 'admin-exam',
                    component: () => import('../views/admin/ExamManage.vue')
                },
                {
                    path: 'submission',
                    name: 'admin-submission',
                    component: () => import('../views/admin/SubmissionManage.vue')
                },
                {
                    path: 'analysis',
                    name: 'admin-analysis',
                    component: () => import('../views/admin/AnalysisPage.vue')
                }
            ]
        },
        // 学生端路由
        {
            path: '/student',
            name: 'student',
            component: StudentLayout,
            redirect: "/student/home",
            children: [
                {
                    path: "home",
                    name: "student-home",
                    component: () => import('../views/student/StudentHome.vue')
                },
                {
                    path: 'editCurrentUser',
                    name: 'student-editCurrentUser',
                    component: () => import('../views/EditCurrentUser.vue')
                },
                {
                    path: 'editPassword',
                    name: 'student-editPassword',
                    component: () => import('../views/EditPassword.vue')
                },
                {
                    path: 'examList',
                    name: 'student-examList',
                    component: () => import('../views/student/ExamList.vue')
                },
                {
                    path: 'takeExam/:examId',
                    name: 'student-takeExam',
                    component: () => import('../views/student/TakeExam.vue')
                },
                {
                    path: 'myRecords',
                    name: 'student-myRecords',
                    component: () => import('../views/student/MyRecords.vue')
                },
                {
                    path: 'practice',
                    component: () => import('../views/student/Practice.vue')
                },
                {
                    path: 'wrongBook',
                    component: () => import('../views/student/WrongBook.vue')
                },
                {
                    path: 'analysis',
                    name: 'student-analysis',
                    component: () => import('../views/student/ScoreAnalysis.vue')
                }
            ]
        },
        // 公共路由
        {
            path: "/login",
            name: "login",
            component: () => import('../views/Login.vue')
        },
        {
            path: "/register",
            name: "register",
            component: () => import('../views/Register.vue')
        },
        {
            path: "/retrievePassword",
            name: "front-retrievePassword",
            component: () => import('../views/RetrievePassword.vue')
        },
        {
            path: "/",
            redirect: "/login"
        }
    ];
    defaultRoutes.push({
        path: '/:pathMatch(.*)*',
        name: 'NotFound',
        component: () => import('../views/404.vue')
    })
    return defaultRoutes;
}

// 不需要登录即可访问的路由
const whiteList = ['/login', '/register', '/retrievePassword']

router.beforeEach((to, from, next) => {
    const token = localStorage.getItem('token')
    const currentUser = localStorage.getItem('currentUser')

    if (whiteList.includes(to.path)) {
        // 白名单直接放行；已登录则跳转对应首页
        if (token && currentUser) {
            const user = JSON.parse(currentUser)
            next(user.type === 'STUDENT' ? '/student' : '/admin')
        } else {
            next()
        }
        return
    }

    // 未登录跳转登录页
    if (!token || !currentUser) {
        next('/login')
        return
    }

    const user = JSON.parse(currentUser)

    // 学生访问管理端 → 重定向到学生端
    if (to.path.startsWith('/admin') && user.type === 'STUDENT') {
        next('/student')
        return
    }

    // 管理员访问学生端 → 重定向到管理端
    if (to.path.startsWith('/student') && user.type === 'ADMIN') {
        next('/admin')
        return
    }

    next()
})

export default router
