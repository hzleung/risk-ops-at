pipeline {
    agent {
        docker {
      image 'mcr.microsoft.com/playwright/java:v1.65.2-noble'
      args '--ipc=host --init'
        }
    }

    options {
        timestamps()
        timeout(time: 30, unit: 'MINUTES')
        disableConcurrentBuilds()
        buildDiscarder(logRotator(
          numToKeepStr: '20',
          artifactNumToKeepStr: '10'
        ))
    }

    parameters {
        choice(name: 'TEST_ENV', choices: ['dev', 'sit', 'uat'], description: 'Test environment')
        string(name: 'TAGS', defaultValue: '@smoke and not @wip and not @quarantine', description: 'Cucumber tag expression')
    }

    environment {
        PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD = '1'
    }

    stages {
        stage('Verify toolchain') {
      steps {
        sh 'java -version'
        sh 'cd functional && ./mvnw -version'
      }
        }

        stage('Run AT') {
      steps {
        sh "cd functional && ./mvnw -B -ntp -pl test-suites -am clean verify -Dtest.env=${params.TEST_ENV} -Dcucumber.filter.tags='${params.TAGS}'"
      }
        }
    }

    post {
        always {
      sh 'cd functional && ./mvnw -B -ntp -pl test-suites allure:report || true'
      junit testResults: 'functional/test-suites/target/failsafe-reports/*.xml', allowEmptyResults: true
      archiveArtifacts artifacts: '''
  functional/test-suites/target/allure-results/**,
  functional/test-suites/target/site/allure-maven-plugin/**,
  functional/test-suites/target/cucumber.json
''', allowEmptyArchive: true, fingerprint: true
        }
    }
}