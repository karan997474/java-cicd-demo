// Sends one message to Slack. A Slack problem never fails the build.
def sendSlack(String text) {
    withCredentials([string(credentialsId: 'slack-webhook', variable: 'SLACK_URL')]) {
        withEnv(["SLACK_TEXT=${text}"]) {
            sh '''
                printf '{"text": "%s"}' "$SLACK_TEXT" |
                curl -sS -f --max-time 15 -H 'Content-Type: application/json' --data @- "$SLACK_URL" ||
                echo "Could not send the Slack alert"
            '''
        }
    }
}

// Runs one Ansible playbook on the AWS server, for staging or production.
def runPlaybook(String playbook, String target) {
    withCredentials([
        usernamePassword(credentialsId: 'nexus-login', usernameVariable: 'NEXUS_USR', passwordVariable: 'NEXUS_PSW'),
        sshUserPrivateKey(credentialsId: 'ec2-key', keyFileVariable: 'SSH_KEY'),
        string(credentialsId: 'ec2-host', variable: 'EC2_HOST')
    ]) {
        withEnv(["PLAYBOOK=${playbook}", "TARGET=${target}"]) {
            sh '''
                ansible-playbook "ansible/$PLAYBOOK" \
                    -i "$EC2_HOST," \
                    -u ubuntu \
                    --private-key "$SSH_KEY" \
                    -e deploy_env="$TARGET" \
                    -e app_version="1.0.$BUILD_NUMBER"
            '''
        }
    }
}

pipeline {
    agent any

    options {
        disableConcurrentBuilds()
    }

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

        stage('Deploy to Staging') {
            when { not { triggeredBy 'TimerTrigger' } }
            steps {
                runPlaybook('deploy.yml', 'staging')
            }
        }

        stage('Integration Test') {
            when { not { triggeredBy 'TimerTrigger' } }
            steps {
                runPlaybook('integration-test.yml', 'staging')
            }
        }

        stage('Approve Production') {
            when { not { triggeredBy 'TimerTrigger' } }
            steps {
                sendSlack(":raised_hand: ${env.JOB_NAME} build #${env.BUILD_NUMBER} works on staging. <${env.BUILD_URL}input/|Approve or reject it>")
                timeout(time: 1, unit: 'HOURS') {
                    input message: 'It works on staging. Put this version live?', ok: 'Deploy to production'
                }
            }
        }

        stage('Deploy to Production') {
            when { not { triggeredBy 'TimerTrigger' } }
            steps {
                runPlaybook('deploy.yml', 'production')
            }
        }
    }

    post {
        always {
            script {
                def result = currentBuild.currentResult
                def icon = result == 'SUCCESS' ? ':white_check_mark:' : result == 'ABORTED' ? ':no_entry_sign:' : ':x:'
                sendSlack("${icon} ${env.JOB_NAME} build #${env.BUILD_NUMBER}: *${result}* - <${env.BUILD_URL}|Open build>")
            }
        }
    }
}
