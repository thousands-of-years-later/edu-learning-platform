pipeline {
    agent any
    options {
        buildDiscarder(logRotator(numToKeepStr: '10'))
        timeout(time: 30, unit: 'MINUTES')
    }
    stages {
        stage('探测构建环境') {
            steps {
                sh '''
                set +e
                echo "HOST=$(hostname)"
                for t in mvn java docker ssh sshpass scp curl tar git unzip; do
                  printf "%-8s -> " "$t"; command -v "$t" || echo "MISSING"
                done
                java -version 2>&1 | head -3
                mvn -v 2>&1 | head -3
                ls -l /var/run/docker.sock 2>&1
                echo "PWD=$(pwd)"
                '''
            }
        }
    }
}
