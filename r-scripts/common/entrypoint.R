args <- commandArgs(trailingOnly = TRUE)
lab_dir <- args[1]
params_file <- args[2]
out_dir <- args[3]

outcome <- tryCatch({
  source(file.path(lab_dir, "algorithm.R"), encoding = "UTF-8")
  params <- jsonlite::fromJSON(params_file, simplifyVector = TRUE)
  list(ok = TRUE, value = run(params))
}, error = function(e) list(ok = FALSE, value = conditionMessage(e)))

if (outcome$ok) {
  jsonlite::write_json(
    outcome$value,
    file.path(out_dir, "result.json"),
    auto_unbox = TRUE,
    digits = NA,
    matrix = "rowmajor",
    dataframe = "rows",
    na = "null"
  )
} else {
  writeLines(enc2utf8(outcome$value), file.path(out_dir, "error.txt"), useBytes = TRUE)
  quit(status = 2)
}
