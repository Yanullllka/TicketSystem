pipeline {
    agent any

    parameters {
        choice(
            name: 'APP_ENV',
            choices: ['dev', 'test'],
            description: 'Выберите конфигурацию приложения'
        )
    }

    environment {
        APP_CONFIG = "config/${params.APP_ENV}.properties"
    }

    stages {

        stage('Configuration') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'ticket-cancellation-secret',
                        variable: 'CANCELLATION_SECRET'
                    )
                ]) {
                    bat '''
                        if not exist "%APP_CONFIG%" (
                            echo Configuration file not found!
                            exit /b 1
                        )

                        if not defined CANCELLATION_SECRET (
                            echo Cancellation secret is missing!
                            exit /b 1
                        )

                        echo Selected environment: %APP_ENV%
                        echo Configuration file: %APP_CONFIG%
                        echo Jenkins secret successfully loaded.
                    '''
                }
            }
        }

        stage('Build') {
            steps {
                bat '"C:/Program Files/JetBrains/IntelliJ IDEA 2026.2.2/plugins/maven-plugin/lib/maven3/bin/mvn.cmd" compile'
            }
        }

        stage('Configuration Validation') {
            steps {
                withCredentials([
                    string(
                        credentialsId: 'ticket-cancellation-secret',
                        variable: 'CANCELLATION_SECRET'
                    )
                ]) {
                    bat '''
                        "C:/Program Files/JetBrains/IntelliJ IDEA 2026.2.2/plugins/maven-plugin/lib/maven3/bin/mvn.cmd" dependency:build-classpath "-Dmdep.outputFile=target/classpath.txt"

                        if errorlevel 1 exit /b 1

                        for /f "usebackq delims=" %%C in ("target/classpath.txt") do (
                            java "-Dapp.config=%APP_CONFIG%" -cp "target/classes;%%C" tickets.config.ConfigurationCheck
                            if errorlevel 1 exit /b 1
                        )
                    '''
                }
            }
        }

        stage('Static Analysis') {
            steps {
                bat '"C:/Program Files/JetBrains/IntelliJ IDEA 2026.2.2/plugins/maven-plugin/lib/maven3/bin/mvn.cmd" checkstyle:check'
            }
        }

        stage('Test') {
            steps {
                bat '"C:/Program Files/JetBrains/IntelliJ IDEA 2026.2.2/plugins/maven-plugin/lib/maven3/bin/mvn.cmd" test'
            }
        }

        stage('Verify') {
            steps {
                bat '"C:/Program Files/JetBrains/IntelliJ IDEA 2026.2.2/plugins/maven-plugin/lib/maven3/bin/mvn.cmd" verify -DskipTests'
            }
        }

        stage('Package') {
            steps {
                bat '"C:/Program Files/JetBrains/IntelliJ IDEA 2026.2.2/plugins/maven-plugin/lib/maven3/bin/mvn.cmd" package -DskipTests'
            }
        }
    }
}