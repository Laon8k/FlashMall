#!/bin/bash
set -e

echo "Waiting for MySQL Master to be ready..."
until mysql -h flashmall-mysql-master -u root -ppassword -e "select 1" > /dev/null 2>&1; do
  sleep 2
done

echo "Setting up replication user on Master..."
mysql -h flashmall-mysql-master -u root -ppassword -e "CREATE USER 'repl'@'%' IDENTIFIED WITH 'mysql_native_password' BY 'password';" || true
mysql -h flashmall-mysql-master -u root -ppassword -e "GRANT REPLICATION SLAVE ON *.* TO 'repl'@'%';"
mysql -h flashmall-mysql-master -u root -ppassword -e "FLUSH PRIVILEGES;"

echo "Getting Master binary log position..."
MASTER_LOG_FILE=$(mysql -h flashmall-mysql-master -u root -ppassword -e "SHOW MASTER STATUS\G" | grep File: | awk '{print $2}')
MASTER_LOG_POS=$(mysql -h flashmall-mysql-master -u root -ppassword -e "SHOW MASTER STATUS\G" | grep Position: | awk '{print $2}')

echo "Configuring Slave to replicate from Master ($MASTER_LOG_FILE at $MASTER_LOG_POS)..."
mysql -u root -ppassword -e "STOP SLAVE;" || true
mysql -u root -ppassword -e "CHANGE MASTER TO MASTER_HOST='flashmall-mysql-master', MASTER_USER='repl', MASTER_PASSWORD='password', MASTER_LOG_FILE='$MASTER_LOG_FILE', MASTER_LOG_POS=$MASTER_LOG_POS;"
mysql -u root -ppassword -e "START SLAVE;"

echo "MySQL Replication Setup Complete!"
mysql -u root -ppassword -e "SHOW SLAVE STATUS\G"
