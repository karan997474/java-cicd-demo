pipeline {
    agent any

    tools {
        maven 'maven3'
    }
     
    triggers {
        pollSCM('H/2 * * * *')
        cron('TZ=Asia/Kolkata\nH 21 * * *')
    }


    stages {
        stage('Build') {
            steps {
                sh 'mvn -B clean compile'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn -B test'
            }
            post {
                always {
                    junit 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Code Analysis') {
            steps {
                withSonarQubeEnv('sonarqube') {
                    sh 'mvn -B org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar'
                }
            }
        }

        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('Package') {
            steps {
                sh 'mvn -B package -DskipTests'
                archiveArtifacts artifacts: 'target/*.jar', fingerprint: true
            }
        }

        stage('Publish to Nexus') {
            when { not { triggeredBy 'TimerTrigger' } }
            environment {
                NEXUS = credentials('nexus-login')
            }
            steps {
                sh '''
                    mvn -B -s ci-settings.xml \
                        org.apache.maven.plugins:maven-deploy-plugin:3.1.4:deploy-file \
                        -Durl=http://nexus:8081/repository/maven-releases/ \
                        -DrepositoryId=nexus \
                        -Dfile=target/java-cicd-demo-1.0.0.jar \
                        -DgroupId=com.example \
                        -DartifactId=java-cicd-demo \
                        -Dversion=1.0.$BUILD_NUMBER \
                        -Dpackaging=jar
                '''
            }
        }

        stage('Deploy to AWS') {
            when { not { triggeredBy 'TimerTrigger' } }
            environment {
                NEXUS = credentials('nexus-login')
                EC2_HOST = credentials('ec2-host')
            }
            steps {
                withCredentials([sshUserPrivateKey(credentialsId: 'ec2-key', keyFileVariable: 'SSH_KEY')]) {
                    sh '''
                        ansible-playbook ansible/deploy.yml \
                            -i "$EC2_HOST," \
                            -u ubuntu \
                            --private-key "$SSH_KEY" \
                            -e app_version=1.0.$BUILD_NUMBER
                    '''
                }
            }
        }
    }

    post {
        always {
            withCredentials([string(credentialsId: 'slack-webhook', variable: 'SLACK_URL')]) {
                withEnv(["RESULT=${currentBuild.currentResult}"]) {
                    sh '''
                        if [ "$RESULT" = "SUCCESS" ]; then ICON=":white_check_mark:"; else ICON=":x:"; fi
                        printf '{"text": "%s %s build #%s: *%s* - <%s|Open build>"}' \
                            "$ICON" "$JOB_NAME" "$BUILD_NUMBER" "$RESULT" "$BUILD_URL" |
                        curl -sS -f --max-time 15 -H 'Content-Type: application/json' --data @- "$SLACK_URL" ||
                        echo "Could not send the Slack alert"
                    '''
                }
            }
        }
    }
}
