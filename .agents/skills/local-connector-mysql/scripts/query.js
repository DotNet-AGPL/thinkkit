const mysql = require('mysql2/promise');
const fs = require('fs');
const path = require('path');

async function queryMySQL() {
  const args = process.argv.slice(2);
  
  if (args.length < 4) {
    console.error('用法: node query.js <host> <user> <password> <database> -q "SQL 语句" [-p port] [-o format] [-f file]');
    console.error('示例: node query.js localhost root password123 mydb -q "SELECT * FROM users" -p 3306');
    process.exit(1);
  }

  const config = {
    host: args[0],
    user: args[1],
    password: args[2],
    database: args[3],
    port: 3306
  };

  let sqlQuery = '';
  let outputFile = '';
  let outputFormat = 'json';

  for (let i = 4; i < args.length; i++) {
    if (args[i] === '-p' || args[i] === '--port') {
      config.port = parseInt(args[i + 1], 10);
      i++;
    } else if (args[i] === '-q' || args[i] === '--query') {
      sqlQuery = args[i + 1];
      i++;
    } else if (args[i] === '-f' || args[i] === '--file') {
      const sqlFile = args[i + 1];
      if (fs.existsSync(sqlFile)) {
        sqlQuery = fs.readFileSync(sqlFile, 'utf8');
      } else {
        console.error(`错误: SQL 文件不存在: ${sqlFile}`);
        process.exit(1);
      }
      i++;
    } else if (args[i] === '-o' || args[i] === '--output') {
      outputFormat = args[i + 1].toLowerCase();
      i++;
    }
  }

  if (!sqlQuery) {
    console.error('错误: 请提供 SQL 查询语句 (-q) 或 SQL 文件 (-f)');
    process.exit(1);
  }

  if (!['json', 'csv', 'table'].includes(outputFormat)) {
    console.error('错误: 输出格式必须是 json、csv 或 table');
    process.exit(1);
  }

  let connection;
  try {
    console.log(`正在执行查询...`);
    connection = await mysql.createConnection(config);
    
    const startTime = Date.now();
    const [rows, fields] = await connection.query(sqlQuery);
    const endTime = Date.now();
    
    console.log(`\n查询执行完成 (${endTime - startTime}ms)`);
    
    if (Array.isArray(rows)) {
      console.log(`返回 ${rows.length} 行数据`);
    } else if (rows.affectedRows !== undefined) {
      console.log(`影响 ${rows.affectedRows} 行`);
      if (rows.insertId) {
        console.log(`新插入记录 ID: ${rows.insertId}`);
      }
    }
    
    if (Array.isArray(rows) && rows.length > 0) {
      console.log('\n--- 查询结果 ---\n');
      
      switch (outputFormat) {
        case 'json':
          console.log(JSON.stringify(rows, null, 2));
          break;
          
        case 'csv':
          const headers = fields.map(f => f.name).join(',');
          console.log(headers);
          rows.forEach(row => {
            const values = fields.map(f => {
              const val = row[f.name];
              if (val === null) return '';
              if (typeof val === 'string' && (val.includes(',') || val.includes('"') || val.includes('\n'))) {
                return '"' + val.replace(/"/g, '""') + '"';
              }
              return String(val);
            }).join(',');
            console.log(values);
          });
          break;
          
        case 'table':
          const colNames = fields.map(f => f.name);
          const colWidths = colNames.map((name, i) => {
            const maxValLen = Math.max(...rows.map(row => String(row[name] ?? '').length));
            return Math.max(name.length, maxValLen) + 2;
          });
          
          const headerLine = colNames.map((name, i) => name.padEnd(colWidths[i])).join('|');
          const separator = colWidths.map(w => '-'.repeat(w)).join('+');
          
          console.log(separator);
          console.log(headerLine);
          console.log(separator);
          
          rows.forEach(row => {
            const line = colNames.map((name, i) => String(row[name] ?? '').padEnd(colWidths[i])).join('|');
            console.log(line);
          });
          console.log(separator);
          break;
      }
    }
    
    console.log('\n✓ 查询执行成功');
    
  } catch (error) {
    console.error('✗ 查询执行失败:', error.message);
    process.exit(1);
  } finally {
    if (connection) {
      await connection.end();
    }
  }
}

queryMySQL();
