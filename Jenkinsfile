pipeline {
    agent any

    options {
        skipDefaultCheckout()
        timeout(time: 60, unit: 'MINUTES')
        buildDiscarder(logRotator(numToKeepStr: '10'))
    }

    environment {
        IMAGE_NAME    = "code212/reservations"
        REGISTRY      = "localhost:5000"
        GIT_SHA       = ""
        DOCKER_DIGEST = ""
    }

    stages {

        // ── Checkout ──────────────────────────────────────────────────────
        stage('Checkout') {
            steps {
                checkout scm
                script {
                    env.GIT_SHA = sh(script: 'git rev-parse --short HEAD', returnStdout: true).trim()
                    echo "SHA: ${env.GIT_SHA} | Build: ${env.BUILD_NUMBER}"
                }
            }
        }

        // ── Chantier 01 : Build + Tests + Migrations Flyway ──────────────
        stage('Maven Verify') {
            steps {
                sh 'mvn -B clean verify'
            }
            post {
                always {
                    // Publier rapports Surefire (tests unitaires)
                    junit testResults: 'target/surefire-reports/TEST-*.xml',
                          allowEmptyResults: true
                    // Publier rapports Failsafe (tests d'intégration Testcontainers)
                    junit testResults: 'target/failsafe-reports/TEST-*.xml',
                          allowEmptyResults: true
                    // Couverture JaCoCo
                    recordCoverage(
                        tools: [[parser: 'JACOCO', pattern: 'target/site/jacoco/jacoco.xml']],
                        qualityGates: [[threshold: 60.0, metric: 'LINE', baseline: 'PROJECT']]
                    )
                }
            }
        }

        // ── Chantier 02 : Pact – Vérification du contrat ─────────────────
        stage('Pact Provider Verification') {
            steps {
                sh 'mvn -B failsafe:integration-test failsafe:verify -Dit.test=BuildResultProviderPactIT'
            }
            post {
                always {
                    junit testResults: 'target/failsafe-reports/TEST-*Pact*.xml',
                          allowEmptyResults: true
                    archiveArtifacts artifacts: 'target/pacts/*.json', allowEmptyArchive: true
                }
            }
        }

        // ── Chantier 03 : Build image Docker + SBOM + Provenance ─────────
        stage('Build & Push Image') {
            when { branch 'main' }
            steps {
                sh """
                    docker build \\
                      --build-arg GIT_SHA=${env.GIT_SHA} \\
                      --build-arg BUILD_NUMBER=${env.BUILD_NUMBER} \\
                      -t ${env.REGISTRY}/${env.IMAGE_NAME}:${env.BUILD_NUMBER} \\
                      -t ${env.REGISTRY}/${env.IMAGE_NAME}:latest \\
                      -f Dockerfile .
                    docker push ${env.REGISTRY}/${env.IMAGE_NAME}:${env.BUILD_NUMBER}
                """
                script {
                    env.DOCKER_DIGEST = sh(
                        script: "docker inspect --format='{{index .RepoDigests 0}}' ${env.REGISTRY}/${env.IMAGE_NAME}:${env.BUILD_NUMBER} 2>/dev/null || docker inspect --format='{{.Id}}' ${env.REGISTRY}/${env.IMAGE_NAME}:${env.BUILD_NUMBER}",
                        returnStdout: true
                    ).trim()
                    echo "Digest: ${env.DOCKER_DIGEST}"
                }
                // Générer attestation de provenance
                sh """
                    mkdir -p reports
                    cat > reports/provenance-${env.BUILD_NUMBER}.json <<EOF
{
  "schemaVersion": "1.0",
  "project": "code212-reservations",
  "gitSha": "${env.GIT_SHA}",
  "buildNumber": "${env.BUILD_NUMBER}",
  "imageRef": "${env.REGISTRY}/${env.IMAGE_NAME}:${env.BUILD_NUMBER}",
  "dockerDigest": "${env.DOCKER_DIGEST}",
  "builtAt": "\$(date -u +%Y-%m-%dT%H:%M:%SZ)",
  "builder": "Jenkins"
}
EOF
                """
                archiveArtifacts artifacts: 'reports/provenance-*.json, target/sbom.json',
                                 allowEmptyArchive: true
            }
        }

        // ── Chantier 03 : Vérification digest avant promotion ────────────
        stage('Verify Digest') {
            when { branch 'main' }
            steps {
                script {
                    def storedDigest = sh(
                        script: "cat reports/digest-${env.BUILD_NUMBER}.txt 2>/dev/null || echo ''",
                        returnStdout: true
                    ).trim()
                    if (storedDigest && storedDigest != env.DOCKER_DIGEST) {
                        error("Digest non concordant ! Attendu: ${storedDigest}, Obtenu: ${env.DOCKER_DIGEST}")
                    }
                    echo "Digest vérifié : ${env.DOCKER_DIGEST}"
                }
            }
        }

        // ── Chantier 04 : Mise à jour manifeste GitOps ───────────────────
        stage('Update K8s Manifest') {
            when { branch 'main' }
            steps {
                sh """
                    sed -i 's|@sha256:[a-f0-9]*|@${env.DOCKER_DIGEST.replace('sha256:', 'sha256:')}|g' k8s/deployment.yaml || true
                    echo "Manifeste mis à jour avec digest ${env.DOCKER_DIGEST}"
                """
                archiveArtifacts artifacts: 'k8s/deployment.yaml'
            }
        }

        // ── Chantier 06 : Métriques DORA ─────────────────────────────────
        stage('DORA Metrics') {
            steps {
                sh """
                    python3 scripts/dora_metrics.py reports/pipeline-events.csv || true
                """
                archiveArtifacts artifacts: 'reports/dora-summary.csv, reports/pipeline-events.csv',
                                 allowEmptyArchive: true
            }
        }

        // ── Promotion manuelle (Chantier 04) ─────────────────────────────
        stage('Approve Promotion') {
            when { branch 'main' }
            steps {
                timeout(time: 30, unit: 'MINUTES') {
                    input message: "Approuver la promotion de ${env.GIT_SHA} (build #${env.BUILD_NUMBER}) ?",
                          ok: 'Promouvoir',
                          submitter: 'encadrant,admin'
                }
            }
        }

        // ── Déploiement (Chantier 04) ─────────────────────────────────────
        stage('Deploy') {
            when { branch 'main' }
            steps {
                echo "Déploiement de l'image ${env.REGISTRY}/${env.IMAGE_NAME}@${env.DOCKER_DIGEST}"
                echo "Argo CD synchronise automatiquement depuis le manifeste k8s/deployment.yaml"
                // En environnement réel : kubectl apply -f k8s/ ou argocd app sync
            }
        }
    }

    post {
        always {
            archiveArtifacts artifacts: 'target/site/jacoco/**', allowEmptyArchive: true
        }
        success {
            echo "Pipeline réussi – SHA: ${env.GIT_SHA} | Build: ${env.BUILD_NUMBER}"
        }
        failure {
            echo "Pipeline échoué – SHA: ${env.GIT_SHA} | Build: ${env.BUILD_NUMBER}"
        }
    }
}
