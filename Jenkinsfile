pipeline {
    agent any

    options {
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 40, unit: 'MINUTES')
        disableConcurrentBuilds()
    }

    triggers {
        // 每 5 分钟检查一次 GitLab main，有新提交就自动构建部署
        pollSCM('H/5 * * * *')
    }

    environment {
        // 部署钩子运行在 192.168.100.3:7180（systemd 用户服务 deploy-hook.service）
        DEPLOY_ENDPOINT = 'http://192.168.100.3:7180/deploy'
        DEPLOY_TOKEN    = '06effd3b57e0db403b6479f89b37a737'
        HEALTH_URL      = 'http://192.168.100.3:7003/api/v1/login'
    }

    stages {
        stage('检出代码') {
            steps {
                sh 'git log -1 --pretty=format:"当前提交 %h %an %s" | tee build-info.txt; echo >> build-info.txt; git rev-parse HEAD >> build-info.txt'
            }
        }

        stage('构建并部署到 192.168.100.3') {
            steps {
                sh '''
                set -eu
                resp=$(curl -sS -m 1800 -w '\\n%{http_code}' -X POST \
                  -H "X-Deploy-Token: ${DEPLOY_TOKEN}" \
                  "${DEPLOY_ENDPOINT}")
                code=$(printf '%s' "$resp" | tail -n 1)
                body=$(printf '%s' "$resp" | sed '$d')
                printf '%s\\n' "$body" | tee deploy-result.json
                echo "钩子返回 HTTP $code"
                [ "$code" = "200" ] || { echo "部署失败"; exit 1; }
                '''
            }
            post {
                success {
                    sh 'echo "部署成功" | tee -a build-info.txt'
                }
            }
        }

        stage('线上验收') {
            steps {
                sh '''
                set -eu
                for i in $(seq 1 30); do
                  code=$(curl -s -o /dev/null -w '%{http_code}' --max-time 3 "${HEALTH_URL}" || true)
                  case "$code" in
                    200|400|401) echo "后端就绪，HTTP $code"; echo "线上验收 HTTP $code" >> build-info.txt; exit 0 ;;
                  esac
                  sleep 3
                done
                echo "后端未就绪"; exit 1
                '''
            }
        }
    }

    post {
        success {
            archiveArtifacts artifacts: 'build-info.txt, deploy-result.json', allowEmptyArchive: true
        }
    }
}
