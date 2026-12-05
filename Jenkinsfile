pipeline {

    agent any

    tools {
        jdk 'JDK17'
        maven 'Maven3'
    }

    environment {
        AWS_REGION = 'ap-south-1'
        ECR_REPOSITORY = 'cicd-demo'
        EKS_CLUSTER = 'cicd-demo-eks'
        IMAGE_TAG = "${BUILD_NUMBER}"
    }

    triggers {
        pollSCM('H/2 * * * *')
    }

    stages {

        // 1. CHECKOUT
        stage('Checkout') {
            steps {
                echo 'Downloading source code from GitHub'
                checkout scm
            }
        }

        // 2. BUILD
        stage('Build') {
            steps {
                echo 'Building Java application using Maven'

                sh '''
                    set -e
                    mvn clean verify
                    ls -lh target/
                '''
            }
        }

        // 3. SONARQUBE ANALYSIS
/*        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        set -e

                   mvn org.sonarsource.scanner.maven:sonar-maven-plugin:5.5.0.6356:sonar \

                        -Dsonar.projectKey=cicd-demo \
                        -Dsonar.projectName=cicd-demo
                    '''
                }
            }
        }

*/


	
stage('SonarQube Analysis') {
    steps {
        echo 'Running SonarQube code analysis'

        withCredentials([
            string(
                credentialsId: 'sonar-token',
                variable: 'SONAR_TOKEN'
            )
        ]) {
            withSonarQubeEnv('SonarQube') {
                sh '''
                    set -e

                    mvn org.sonarsource.scanner.maven:sonar-maven-plugin:5.5.0.6356:sonar \
                    -Dsonar.projectKey=cicd-demo \
                    -Dsonar.projectName=cicd-demo \
                    -Dsonar.host.url="$SONAR_HOST_URL" \
                    -Dsonar.token="$SONAR_TOKEN"
                '''
            }
        }
    }
}

              

        // 4. QUALITY GATE
/*        stage('Quality Gate') {
            steps {
                timeout(time: 5, unit: 'MINUTES') {
                    waitForQualityGate(abortPipeline: true)
                }
            }
        }

*/

stage('Quality Gate') {
    steps {
        timeout(time: 5, unit: 'MINUTES') {
            script {
                def qg = waitForQualityGate()

                echo "Quality Gate Status: ${qg.status}"

                if (qg.status != 'OK') {
                    error "SonarQube Quality Gate Failed!"
                }
            }
        }
    }
}



        // 5. DOCKER BUILD
        stage('Docker Build') {
            steps {
                echo 'Creating Docker image'

                sh '''
                    set -e
                    docker build -t cicd-demo:${BUILD_NUMBER} .
                '''
            }
        }

        // 6. TRIVY SCAN

	stage('Trivy Security Scan') {

            steps {
        echo 'Scanning Docker image for vulnerabilities'

            sh '''
            export TMPDIR=/var/tmp/trivy-tmp

            trivy image \
            --ignore-unfixed \
            --exit-code 1 \
            --severity HIGH,CRITICAL \
            "${ECR_REPOSITORY}:${IMAGE_TAG}"
        '''

    }
}

        // 7. PUSH IMAGE TO ECR
        stage('Push Image to ECR') {
            steps {
                echo 'Pushing Docker image to Amazon ECR'

                sh '''
                    set -e

                    AWS_ACCOUNT_ID=$(aws sts get-caller-identity \
                    --query Account --output text)

                    ECR_URI=${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com/${ECR_REPOSITORY}

                    aws ecr get-login-password \
                    --region ${AWS_REGION} | \
                    docker login \
                    --username AWS \
                    --password-stdin \
                    ${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com

                    docker tag \
                    cicd-demo:${BUILD_NUMBER} \
                    ${ECR_URI}:${BUILD_NUMBER}

                    docker push ${ECR_URI}:${BUILD_NUMBER}
                '''
            }
        }

        // 8. DEPLOY TO EKS
        stage('Deploy to EKS') {
            steps {
                echo 'Deploying ECR image to EKS'

                sh '''
                    set -e

                    AWS_ACCOUNT_ID=$(aws sts get-caller-identity \
                    --query Account --output text)

                    export IMAGE_URI=${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com/${ECR_REPOSITORY}:${BUILD_NUMBER}

                    aws eks update-kubeconfig \
                    --region ${AWS_REGION} \
                    --name ${EKS_CLUSTER}

                    envsubst < k8s/deployment.yaml | kubectl apply -f -

                    kubectl rollout status deployment/java-demo \
                    --timeout=180s

                    kubectl get pods
                    kubectl get services
                '''
            }
        }
    }

    post {
        success {
            echo 'CI/CD Pipeline completed successfully!'
        }

        failure {
            echo 'CI/CD Pipeline failed. Check the failed stage and console output.'
        }

        always {
            echo 'Pipeline execution completed.'
        }
    }
}
