pipeline {
    agent any

    tools {
        maven 'maven3'
    }
     
    triggers {
        pollSCM('H/2 * * * *')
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
    }
}
