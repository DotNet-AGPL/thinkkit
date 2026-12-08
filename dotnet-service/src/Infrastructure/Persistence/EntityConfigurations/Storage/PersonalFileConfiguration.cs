using Microsoft.EntityFrameworkCore;
using Microsoft.EntityFrameworkCore.Metadata.Builders;
using Domain.Storage.Aggregates.PersonalFileAggregate;

namespace Infrastructure.Persistence.EntityConfigurations.Storage;

/// <summary>个人文件实体配置</summary>
public class PersonalFileConfiguration : IEntityTypeConfiguration<PersonalFile>
{
    public void Configure(EntityTypeBuilder<PersonalFile> builder)
    {
        builder.ToTable("personal_file");

        builder.Property(x => x.FileData).HasColumnName("file_data").HasMaxLength(500);

        builder.HasIndex(x => x.Code);
        builder.HasIndex(x => x.CreateByCode);
    }
}
