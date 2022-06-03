#!/bin/bash

CURR_DIR=$( cd $( dirname "$0" ) && pwd -P )

cd model/model

target="\.\.\/\.\."
replacement="platform:\/resource"

sed -i "s/$target/$replacement/g" script.ecore
sed -i "s/$target/$replacement/g" script.genmodel
