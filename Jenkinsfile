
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

        AWS_ACCOUNT_ID = ''

        ECR_URI = ''

        IMAGE_TAG = "${BUILD_NUMBER}"

        IMAGE_URI = ''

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

                sh 'mvn clean verify'

                sh 'ls -lh target/'

            }
        }

        // 3. SONARQUBE

        stage('SonarQube Analysis') {

            steps {

                withSonarQubeEnv('SonarQube') {

                    sh '''
                    mvn sonar:sonar \
                    -Dsonar.projectKey=cicd-demo \
                    -Dsonar.projectName=cicd-demo
                    '''

                }

            }
        }

        stage('Quality Gate') {

            steps {

                timeout(time: 5, unit: 'MINUTES') {

                    waitForQualityGate(
                        abortPipeline: true
                    )

                }

            }
        }

        // 4. DOCKER BUILD

        stage('Docker Build') {

            steps {

                script {

                    echo 'Creating Docker image'

                    sh """
                    docker build \
                    -t ${ECR_REPOSITORY}:${IMAGE_TAG} .
                    """

                }

            }
        }

        // 5. TRIVY SCAN

        stage('Trivy Security Scan') {

            steps {

                echo 'Scanning Docker image for vulnerabilities'

                sh """
                trivy image \
                --ignore-unfixed \
                --exit-code 1 \
                --severity HIGH,CRITICAL \
                ${ECR_REPOSITORY}:${IMAGE_TAG}
                """

            }
        }

        // 6. PUSH TO ECR

        stage('Push Image to ECR') {

            steps {

                script {

                    echo 'Pushing Docker image to Amazon ECR'

                    sh """
                    export AWS_ACCOUNT_ID=\$(aws sts get-caller-identity \
                    --query Account --output text)

                    export ECR_URI=\${AWS_ACCOUNT_ID}.dkr.ecr.\${AWS_REGION}.amazonaws.com/\${ECR_REPOSITORY}

                    aws ecr get-login-password \
                    --region ${AWS_REGION} | \
                    docker login \
                    --username AWS \
                    --password-stdin \
                    \${AWS_ACCOUNT_ID}.dkr.ecr.${AWS_REGION}.amazonaws.com

                    docker tag \
                    ${ECR_REPOSITORY}:${IMAGE_TAG} \
                    \${ECR_URI}:${IMAGE_TAG}

                    docker push \${ECR_URI}:${IMAGE_TAG}
                    """

                }

            }
        }

        // 7. DEPLOY TO EKS

        stage('Deploy to EKS') {

            steps {

                script {

                    echo 'Deploying ECR image to EKS'

                    sh """
                    export AWS_ACCOUNT_ID=\$(aws sts get-caller-identity \
                    --query Account --output text)

                    export IMAGE_URI=\${AWS_ACCOUNT_ID}.dkr.ecr.\${AWS_REGION}.amazonaws.com/\${ECR_REPOSITORY}:${IMAGE_TAG}

                    aws eks update-kubeconfig \
                    --region ${AWS_REGION} \
                    --name ${EKS_CLUSTER}

                    envsubst < k8s/deployment.yaml | kubectl apply -f -

                    kubectl rollout status deployment/java-demo \
                    --timeout=180s

                    kubectl get pods

                    kubectl get services
                    """

                }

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
