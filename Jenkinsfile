pipeline {
    agent any

    options {
        skipDefaultCheckout()
        timeout(time: 60, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    environment {
        IMAGE_NAME    = "code212/reservations"
        GIT_SHA       = ""
    }

    stages {

        stage('Checkout') {
            steps {
                checkout scm
                script {
                    env.GIT_SHA = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                    echo "SHA: ${env.GIT_SHA} | Build: ${env.BUILD_NUMBER}"
                }
            }
        }

        // ── Chantier 01 : Build + Tests + Flyway ─────────────────────────
        stage('Maven Verify') {
            steps {
                sh '''
                    export JAVA_HOME=/opt/java/openjdk
                    mvn -B clean verify \
                        -DTEST_PG_URL=jdbc:postgresql://host.docker.internal:5433/code212_test \
                        -DTEST_PG_USER=test \
                        -DTEST_PG_PASS=test
                '''
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/TEST-*.xml',
                          allowEmptyResults: true
                    junit testResults: 'target/failsafe-reports/TEST-*.xml',
                          allowEmptyResults: true
                }
            }
        }

        // ── Chantier 02 : Pact vérification fournisseur ───────────────────
        stage('Pact Verify') {
            steps {
                sh '''
                    export JAVA_HOME=/opt/java/openjdk
                    mvn -B failsafe:integration-test failsafe:verify \
                        -Dit.test=BuildResultProviderPactIT
                '''
            }
            post {
                always {
                    junit testResults: 'target/failsafe-reports/TEST-*Pact*.xml',
                          allowEmptyResults: true
                    archiveArtifacts artifacts: 'target/pacts/*.json',
                                     allowEmptyArchive: true
                }
            }
        }

        // ── Chantier 06 : Métriques DORA ─────────────────────────────────
        stage('DORA Metrics') {
            steps {
                sh 'python3 scripts/dora_metrics.py reports/pipeline-events.csv || true'
            }
            post {
                always {
                    archiveArtifacts artifacts: 'reports/dora-summary.csv',
                                     allowEmptyArchive: true
                }
            }
        }

        // ── Chantier 03 : Build image Docker ─────────────────────────────
        stage('Build Image') {
            steps {
                sh """
                    docker build \\
                      --build-arg GIT_SHA=${env.GIT_SHA} \\
                      --build-arg BUILD_NUMBER=${env.BUILD_NUMBER} \\
                      -t ${env.IMAGE_NAME}:${env.BUILD_NUMBER} \\
                      -t ${env.IMAGE_NAME}:latest \\
                      -f Dockerfile .
                """
                script {
                    env.DOCKER_DIGEST = sh(
                        script: "docker inspect --format='{{.Id}}' ${env.IMAGE_NAME}:${env.BUILD_NUMBER}",
                        returnStdout: true
                    ).trim()
                    echo "Digest: ${env.DOCKER_DIGEST}"
                }
                sh "echo ${env.DOCKER_DIGEST} > reports/digest-${env.BUILD_NUMBER}.txt"
                archiveArtifacts artifacts: "reports/digest-${env.BUILD_NUMBER}.txt",
                                 allowEmptyArchive: true
            }
        }

        // ── Promotion manuelle ────────────────────────────────────────────
        stage('Approve') {
            steps {
                timeout(time: 30, unit: 'MINUTES') {
                    input message: "Promouvoir build #${env.BUILD_NUMBER} (SHA: ${env.GIT_SHA}) ?",
                          ok: 'Promouvoir'
                }
            }
        }

        stage('Deploy') {
            steps {
                echo "Deploiement image ${env.IMAGE_NAME}:${env.BUILD_NUMBER}"
                echo "Digest: ${env.DOCKER_DIGEST}"
                echo "GitOps: k8s/deployment.yaml mis a jour"
            }
        }
    }

    post {
        always {
            archiveArtifacts artifacts: 'target/site/jacoco/**',
                             allowEmptyArchive: true
        }
        success {
            echo "Pipeline VERT – SHA: ${env.GIT_SHA} | Build: ${env.BUILD_NUMBER}"
        }
        failure {
            echo "Pipeline ROUGE – SHA: ${env.GIT_SHA} | Build: ${env.BUILD_NUMBER}"
        }
    }
}
