# Docker Hadoop 最简启动（apache/hadoop:3.3.6）

## 启动命令

```bash
docker network create rec-hadoop-net
docker run -d --name rec-hadoop-namenode --network rec-hadoop-net -p 9870:9870 -p 9000:9000 -e ENSURE_NAMENODE_DIR=/tmp/hadoop-root/dfs/name -e CORE-SITE.XML_fs.defaultFS=hdfs://rec-hadoop-namenode:9000 -e CORE-SITE.XML_fs.default.name=hdfs://rec-hadoop-namenode:9000 -e HDFS-SITE.XML_dfs.namenode.rpc-address=rec-hadoop-namenode:9000 -e HDFS-SITE.XML_dfs.replication=1 swr.cn-north-4.myhuaweicloud.com/ddn-k8s/docker.io/apache/hadoop:3.3.6 hdfs namenode
docker run -d --name rec-hadoop-datanode --network rec-hadoop-net -p 9864:9864 -p 9866:9866 -e CORE-SITE.XML_fs.defaultFS=hdfs://rec-hadoop-namenode:9000 -e CORE-SITE.XML_fs.default.name=hdfs://rec-hadoop-namenode:9000 -e HDFS-SITE.XML_dfs.datanode.hostname=192.168.31.94 -e HDFS-SITE.XML_dfs.client.use.datanode.hostname=true -e HDFS-SITE.XML_dfs.datanode.use.datanode.hostname=true swr.cn-north-4.myhuaweicloud.com/ddn-k8s/docker.io/apache/hadoop:3.3.6 hdfs datanode
```

## 访问地址

- HDFS NameNode UI: `http://192.168.31.94:9870`
- HDFS 连接地址: `hdfs://192.168.31.94:9000`

## 常用命令

```bash
docker ps
docker logs -f rec-hadoop-namenode
docker logs -f rec-hadoop-datanode
docker restart rec-hadoop-namenode rec-hadoop-datanode
docker stop rec-hadoop-namenode rec-hadoop-datanode
```
