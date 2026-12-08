const mysql = require('mysql2/promise');
const path = require('path');

async function connectMySQL() {
  const args = process.argv.slice(2);
  
  if (args.length < 4) {
    console.error('用法: node connect.js <host> <user> <password> <database> [-p port]');
    console.error('示例: node connect.js localhost root password123 mydb -p 3306');
    process.exit(1);
  }

  const config = {
    host: args[0],
    user: args[1],
    password: args[2],
    database: args[3],
    port: 3306
  };

  const portIndex = args.indexOf('-p');
  if (portIndex !== -1 && args[portIndex + 1]) {
    config.port = parseInt(args[portIndex + 1], 10);
  } else {
    const portIndex2 = args.indexOf('--port');
    if (portIndex2 !== -1 && args[portIndex2 + 1]) {
      config.port = parseInt(args[portIndex2 + 1], 10);
    }
  }

  let connection;
  try {
    console.log(`正在连接到 MySQL 服务器: ${config.host}:${config.port}...`);
    connection = await mysql.createConnection(config);
    console.log('✓ 连接成功！');
    
    const [rows] = await connection.query('SELECT VERSION() as version');
    console.log(`MySQL 版本: ${rows[0].version}`);
    
    const [tables] = await connection.query('SHOW TABLES');
    console.log(`\n数据库 "${config.database}" 中的表:`);
    if (tables.length === 0) {
      console.log('  (空数据库)');
    } else {
      tables.forEach(table => {
        const tableName = Object.values(table)[0];
        console.log(`  - ${tableName}`);
      });
    }
    
    console.log('\n连接信息:');
    console.log(`  主机: ${config.host}`);
    console.log(`  端口: ${config.port}`);
    console.log(`  用户: ${config.user}`);
    console.log(`  数据库: ${config.database}`);
    
  } catch (error) {
    console.error('✗ 连接失败:', error.message);
    process.exit(1);
  } finally {
    if (connection) {
      await connection.end();
      console.log('\n连接已关闭。');
    }
  }
}

connectMySQL();
