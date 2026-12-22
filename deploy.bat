@echo off

if not defined CABL_HOME (
  echo ERROR: CABL_HOME is not defined. 1>&2
  exit /b 1
)

xcopy openedge-plugin\target\sonar-openedge-plugin-*.jar %CABL_HOME%\sonarqube_extensions\downloads /y
echo ---------------------------
echo RESTART SONARQUBE CONTAINER
echo ---------------------------
